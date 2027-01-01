package lila.tournament

import chess.Clock.{ IncrementSeconds, LimitSeconds }
import chess.Rated
import reactivemongo.api.bson.*

import java.time.{ LocalDateTime, LocalTime, YearMonth, ZoneId }

import lila.common.LilaScheduler
import lila.core.i18n.{ Translate, tres }
import lila.core.tournament.Status
import lila.db.dsl.{ *, given }
import lila.ui.Icon

/* showdrez-play: torneios de escudo mensais, sem o resto da grade automática do Lichess.
 *
 * A grade fica na coleção showdrez_escudo, um documento por modalidade, lida a cada minuto
 * (mudar a grade não pede reinício). Veja showdrez/mongo/escudos.sh.
 *   { _id: "bullet", nome: "Bullet", ativo: true, dia: 15, hora: "20:00", minutos: 60, limite: 60,
 *     incremento: 0, meses: { "2027-02": { dia: 20, hora: "19:00" }, "2027-07": { pular: true } } }
 * Dia e hora são de Brasília. Há sempre um torneio marcado por modalidade: o próximo. Se a grade mudar,
 * o torneio já marcado é ajustado e mantém o link. Torneio começado nunca é alterado. */
final private class EscudoScheduler(
    escudoColl: Coll,
    tournamentRepo: TournamentRepo,
    cached: TournamentCache
)(using Executor, Scheduler):

  import EscudoScheduler.*

  private given BSONDocumentHandler[Excecao] = Macros.handler
  private given BSONDocumentHandler[Grade] = Macros.handler

  LilaScheduler("EscudoScheduler", _.Every(1.minute), _.AtMost(30.seconds), _.Delay(20.seconds)):
    for
      grades <- escudoColl.list[Grade](bdoc("ativo" -> true))
      agora = nowInstant
      tours <- tournamentRepo.escudosDesde(agora.minus(40.days))
      _ <- grades.sequentiallyVoid: g =>
        acao(g, tours, agora) match
          case Acao.Criar(t) =>
            logger.info(s"escudo criado: ${t.name} ${t.id} ${t.startsAt}")
            tournamentRepo.insert(t).void
          case Acao.Ajustar(t) =>
            logger.info(s"escudo ajustado: ${t.name} ${t.id} ${t.startsAt}")
            for _ <- tournamentRepo.update(t) yield cached.tourCache.clear(t.id)
          case Acao.Nada => funit
          case Acao.Invalida(motivo) =>
            logger.error(s"showdrez_escudo ${g._id}: $motivo")
            funit
    yield ()

private object EscudoScheduler:

  val fuso = ZoneId.of("America/Sao_Paulo")

  case class Excecao(dia: Option[Int], hora: Option[String], pular: Option[Boolean])

  case class Grade(
      _id: String, // bullet, blitz, rapid
      nome: String,
      ativo: Boolean,
      dia: Int,
      hora: String, // HH:mm, horário de Brasília
      minutos: Int,
      limite: Int, // segundos
      incremento: Int, // segundos
      meses: Option[Map[String, Excecao]]
  ):
    def excecao(mes: YearMonth): Option[Excecao] = meses.flatMap(_.get(mes.toString))

    // None: mês pulado. Dia 31 em mês de 30 vira o último dia.
    def quando(mes: YearMonth): Option[Instant] =
      val e = excecao(mes)
      Option.unless(e.exists(_.pular.has(true))):
        val dia = e.flatMap(_.dia).getOrElse(this.dia).atLeast(1).atMost(mes.lengthOfMonth)
        LocalDateTime
          .of(mes.atDay(dia), LocalTime.parse(e.flatMap(_.hora).getOrElse(hora)))
          .atZone(fuso)
          .toInstant

    def clock = chess.Clock.Config(LimitSeconds(limite), IncrementSeconds(incremento))

  enum Acao:
    case Criar(tour: Tournament)
    case Ajustar(tour: Tournament)
    case Nada
    case Invalida(motivo: String)

  private[tournament] val nomesMes = Vector(
    "Janeiro",
    "Fevereiro",
    "Março",
    "Abril",
    "Maio",
    "Junho",
    "Julho",
    "Agosto",
    "Setembro",
    "Outubro",
    "Novembro",
    "Dezembro"
  )

  def mesDe(at: Instant): YearMonth = YearMonth.from(at.atZone(fuso))

  private def titulo(g: Grade, mes: YearMonth) =
    s"Escudo ${g.nome} — ${nomesMes(mes.getMonthValue - 1)} ${mes.getYear}"

  /* tours: escudos recentes e futuros, de todas as modalidades */
  def acao(g: Grade, tours: List[Tournament], agora: Instant): Acao =
    TournamentShield.Category.byKey.get(g._id) match
      case None => Acao.Invalida("modalidade desconhecida")
      case Some(categ) =>
        scala.util.Try(proxima(g, categ, tours, agora)).fold(e => Acao.Invalida(e.getMessage), identity)

  private def proxima(
      g: Grade,
      categ: TournamentShield.Category,
      tours: List[Tournament],
      agora: Instant
  ): Acao =
    val meus = tours.filter(categ.matches)
    val jogados = meus.filterNot(_.isCreated).map(t => mesDe(t.startsAt)).toSet
    val hoje = mesDe(agora)
    // primeiro mês com data no futuro em que o escudo ainda não foi jogado
    val alvo = (0 to 12).view
      .map(hoje.plusMonths(_))
      .filterNot(jogados)
      .flatMap(m => g.quando(m).filter(_.isAfter(agora)).map(m -> _))
      .headOption
    alvo.fold(Acao.Nada): (mes, at) =>
      // um por modalidade: o que já está marcado é ajustado, com o mesmo link
      meus.find(_.isCreated) match
        // prestes a começar, ou atrasado por reinício: não mexe
        case Some(t) if t.startsAt.isBefore(agora.plusSeconds(120)) => Acao.Nada
        case Some(t) =>
          val novo = t.copy(
            name = titulo(g, mes),
            startsAt = at,
            minutes = g.minutos,
            clock = g.clock,
            schedule = Scheduled(Schedule.Freq.Shield, at.dateTime).some
          )
          if novo.name == t.name && novo.startsAt == t.startsAt && novo.minutes == t.minutes && novo.clock == t.clock
          then Acao.Nada
          else valida(novo, categ)(Acao.Ajustar(novo))
        case None =>
          val novo = novoTorneio(g, mes, at, agora)
          valida(novo, categ)(Acao.Criar(novo))

  // o ritmo precisa pertencer à modalidade, senão o vencedor não levaria o escudo certo
  private def valida(t: Tournament, categ: TournamentShield.Category)(ok: Acao): Acao =
    if !categ.matches(t) then Acao.Invalida(s"o ritmo ${t.clock.show} não é de ${categ.name}")
    else if t.minutes < 10 || t.minutes > 720 then Acao.Invalida(s"duração inválida: ${t.minutes}")
    else ok

  private def novoTorneio(g: Grade, mes: YearMonth, at: Instant, agora: Instant) =
    Tournament(
      id = Tournament.makeId,
      name = titulo(g, mes),
      status = Status.created,
      clock = g.clock,
      minutes = g.minutos,
      variant = chess.variant.Standard,
      position = none,
      rated = Rated.Yes,
      // sem o mínimo de partidas valendo rating que o Lichess exige nos escudos
      conditions = TournamentCondition.All.empty,
      schedule = Scheduled(Schedule.Freq.Shield, at.dateTime).some,
      nbPlayers = 0,
      createdAt = agora,
      createdBy = UserId.lichess,
      startsAt = at,
      description = s"""O Escudo ${g.nome} é único.
Quem vence fica com ele no perfil até o próximo torneio e depois o defende!""".some,
      spotlight = Spotlight(
        iconFont = Icon.Shield.some,
        headline = s"Dispute o Escudo ${g.nome}",
        homepageHours = 6.some
      ).some
    )

/* Os escudos ficam gravados em português; quem usa o site em outro idioma vê o nome e os textos traduzidos. */
private object EscudoTextos:

  private val padraoNome = """^Escudo (.+) — (\p{L}+) (\d{4})$""".r
  private val padraoDescricao = """(?s)^O Escudo (.+?) é único\..*""".r
  private val padraoChamada = """^Dispute o Escudo (.+)$""".r

  private val meses = Map(
    "Janeiro" -> ("January", "Enero"),
    "Fevereiro" -> ("February", "Febrero"),
    "Março" -> ("March", "Marzo"),
    "Abril" -> ("April", "Abril"),
    "Maio" -> ("May", "Mayo"),
    "Junho" -> ("June", "Junio"),
    "Julho" -> ("July", "Julio"),
    "Agosto" -> ("August", "Agosto"),
    "Setembro" -> ("September", "Septiembre"),
    "Outubro" -> ("October", "Octubre"),
    "Novembro" -> ("November", "Noviembre"),
    "Dezembro" -> ("December", "Diciembre")
  )

  private def en(modalidade: String) = if modalidade == "Rápida" then "Rapid" else modalidade

  def nome(gravado: String)(using Translate): String = gravado match
    case padraoNome(m, mes, ano) =>
      meses
        .get(mes)
        .fold(gravado): (mesEn, mesEs) =>
          tres(gravado, s"${en(m)} Shield — $mesEn $ano", s"Escudo $m — $mesEs $ano")
    case _ => gravado

  def descricao(gravada: String)(using Translate): String = gravada match
    case padraoDescricao(m) =>
      tres(
        gravada,
        s"The ${en(m)} Shield is unique.\nThe winner keeps it on their profile until the next tournament, and then defends it!",
        s"El Escudo $m es único.\n¡Quien gana lo conserva en su perfil hasta el próximo torneo y después lo defiende!"
      )
    case _ => gravada

  def chamada(gravada: String)(using Translate): String = gravada match
    case padraoChamada(m) =>
      tres(gravada, s"Battle for the ${en(m)} Shield", s"Disputa el Escudo $m")
    case _ => gravada
