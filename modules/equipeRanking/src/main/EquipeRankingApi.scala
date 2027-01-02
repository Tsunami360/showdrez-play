package lila.equipeRanking

import reactivemongo.api.bson.*
import reactivemongo.api.indexes.{ Index, IndexType }
import scalalib.ThreadLocalRandom

import java.time.YearMonth

import lila.core.EscudoEquipe
import lila.core.userId.UserId
import lila.db.dsl.{ *, given }

final class EquipeRankingApi private[equipeRanking] (
    colls: EquipeRankingColls,
    fontes: Fontes,
    userApi: lila.core.user.UserApi,
    lightUserApi: lila.core.user.LightUserApi,
    cacheApi: lila.memo.CacheApi
)(using Executor):

  import Regras.*

  private given BSONDocumentHandler[Config] = Macros.handler
  private given BSONDocumentHandler[Resultado] = Macros.handler
  private given BSONDocumentHandler[TorneioDaEquipe] = Macros.handler
  private given BSONDocumentHandler[Etapa] = Macros.handler
  private given BSONDocumentHandler[Temporada] = Macros.handler
  private given BSONDocumentHandler[Vale] = Macros.handler
  private given BSONDocumentHandler[Trofeu] = Macros.handler

  // ---- ligar e desligar ----

  def config(eq: TeamId): Fu[Option[Config]] = colls.config.byId[Config](eq)
  def ativo(eq: TeamId): Fu[Boolean] = config(eq).dmap(_.exists(_.ativo))

  def liga(eq: TeamId): Funit =
    val anterior = mesDe(nowInstant).minusMonths(1).toString
    for
      antes <- config(eq)
      // não distribui escudo de mês em que o ranking estava desligado
      fechado = antes.map(_.fechado).filter(_ > anterior) | anterior
      _ <- colls.config.update.one(bid(eq), Config(eq, true, fechado), upsert = true)
      _ <- registraEncerrados(eq, none)
      _ <- recarregaEscudos()
    yield cache.synchronous().invalidateAll()

  def desliga(eq: TeamId): Funit = for
    _ <- colls.config.updateField(bid(eq), "ativo", false)
    _ <- recarregaEscudos()
  yield ()

  // ---- resultados ----

  private[equipeRanking] def registra(tipo: String, id: String): Funit =
    for
      torneio <- if tipo == "arena" then fontes.arena(id) else fontes.suico(id)
      liga <- torneio.so(t => ativo(t.eq))
      _ <- torneio
        .ifTrue(liga)
        .so: t =>
          colls.torneio.update.one(bid(t._id), t, upsert = true).void
    yield ()

  /* pega o que faltou: histórico ao ligar, e o que terminou enquanto o servidor reiniciava */
  private def registraEncerrados(eq: TeamId, desde: Option[Instant]): Funit = for
    todos <- fontes.encerrados(eq, desde)
    ja <- colls.torneio.primitive[String](inIds(todos.map(_._2)), "_id").dmap(_.toSet)
    _ <- todos.filterNot((_, id) => ja(id)).sequentiallyVoid((tipo, id) => registra(tipo, id))
  yield ()

  private def seletor(eq: TeamId, p: Periodo): Fu[Bdoc] =
    def entre(de: Instant, ate: Instant) =
      fuccess(bdoc("eq" -> eq, "fim" -> bdoc("$gte" -> de, "$lt" -> ate)))
    p match
      case Periodo.Mes(m) => entre(comeco(m), comeco(m.plusMonths(1)))
      case Periodo.Ano(a) => entre(comeco(YearMonth.of(a, 1)), comeco(YearMonth.of(a + 1, 1)))
      case Periodo.Geral => fuccess(bdoc("eq" -> eq))
      case Periodo.DaTemporada(id, etapa) =>
        colls.vale
          .primitive[String](bdoc("tp" -> id) ++ etapa.so(e => bdoc("et" -> e)), "_id")
          .map(ids => inIds(ids) ++ bdoc("eq" -> eq))

  private def calcula(eq: TeamId, p: Periodo): Fu[List[Linha]] = for
    sel <- seletor(eq, p)
    torneios <- colls.torneio.list[TorneioDaEquipe](sel)
    users = torneios.flatMap(_.r.map(_.u)).distinct
    fora <- users.nonEmpty.so(userApi.filterLame(users))
  yield classifica(torneios, fora)

  private val cache = cacheApi[(TeamId, Periodo), List[Linha]](64, "equipeRanking.classificacao"):
    _.expireAfterWrite(20.seconds).maximumSize(512).buildAsyncFuture(calcula.tupled)

  def classificacao(eq: TeamId, p: Periodo): Fu[List[Linha]] = for
    linhas <- cache.get(eq -> p)
    _ <- lightUserApi.preloadMany(linhas.map(_.user))
  yield linhas

  // ---- campeão do mês ----

  /* o dono do escudo em vigor e a disputa deste mês */
  def painel(eq: TeamId): Fu[Option[Painel]] =
    config(eq).flatMap:
      _.filter(_.ativo).so: c =>
        val m = mesDe(nowInstant)
        for
          campeao <- colls.trofeu.byId[Trofeu](Trofeu.idDoMes(eq, c.mesFechado))
          _ <- lightUserApi.preloadMany(campeao.map(_.u).toList)
          linhas <- classificacao(eq, Periodo.Mes(m))
        yield Painel(campeao, m, linhas).some

  private def premia(
      t: Periodo => Fu[List[Linha]],
      p: Periodo,
      eq: TeamId,
      id: String,
      tipo: String,
      chave: String,
      exigeMinimo: Boolean
  ): Funit =
    for
      linhas <- t(p)
      nome <- fontes.equipe(eq).dmap(_.map(_.name))
      _ <- campeao(linhas, exigeMinimo) match
        case Some(l) =>
          val trofeu = Trofeu(id, tipo, eq, nome | eq.value, l.user, chave, nowInstant)
          colls.trofeu.update.one(bid(id), trofeu, upsert = true).void
        case None => colls.trofeu.delete.one(bid(id)).void
    yield ()

  private def premiaMes(eq: TeamId, m: YearMonth, exigeMinimo: Boolean = true): Funit =
    premia(calcula(eq, _), Periodo.Mes(m), eq, Trofeu.idDoMes(eq, m), Trofeu.mes, m.toString, exigeMinimo)

  private def premiaTemporada(t: Temporada, exigeMinimo: Boolean = true): Funit =
    premia(
      calcula(t.eq, _),
      Periodo.DaTemporada(t._id, none),
      t.eq,
      Trofeu.idDaTemporada(t._id),
      Trofeu.temporada,
      t.nome,
      exigeMinimo
    )

  private def fechaMeses(c: Config): Fu[Boolean] =
    mesesAFechar(c.mesFechado, nowInstant) match
      case Nil => fuFalse
      case meses =>
        fontes
          .arenaAtrasada(c._id, comeco(meses.last.plusMonths(1)))
          .flatMap:
            if _ then fuFalse
            else
              for
                _ <- registraEncerrados(c._id, comeco(meses.head).some)
                _ <- meses.sequentiallyVoid(premiaMes(c._id, _))
                _ <- colls.config.updateField(bid(c._id), "fechado", meses.last.toString)
              yield
                logger.info(s"${c._id}: campeão de ${meses.mkString(", ")} decidido")
                true

  /* selo ao lado do nome: só equipes públicas com o ranking ligado, só contas em situação normal */
  def recarregaEscudos(): Funit = for
    configs <- colls.config.list[Config](bdoc("ativo" -> true))
    equipes <- fontes.equipesDe(configs.map(_._id))
    publicas = equipes.filter(_.publica).map(e => e._id -> e.name).toMap
    trofeus <- colls.trofeu.byIds[Trofeu, String]:
      configs.filter(c => publicas.contains(c._id)).map(c => Trofeu.idDoMes(c._id, c.mesFechado))
    users <- userApi.byIds(trofeus.map(_.u))
    mostra = users.filter(u => u.enabled.yes && !u.lame && u.kid.no).map(_.id).toSet
  yield EscudoEquipe.troca:
    trofeus
      .filter(t => mostra(t.u))
      .flatMap(t => t.mes.map(m => t.u -> EscudoEquipe.Escudo(m, publicas.getOrElse(t.eq, t.eqNome))))
      // campeão em mais de uma equipe: um escudo só no nome, sempre o mesmo; no perfil aparecem todos
      .sortBy(_._2.equipe)
      .reverse
      .toMap

  /* troféus permanentes, mais novos primeiro. Equipe que esconde os membros não aparece. */
  def trofeusDe(user: User): Fu[List[Trofeu]] =
    (!user.lame).so:
      for
        todos <- colls.trofeu.find(bdoc("u" -> user.id)).sort(sort.desc("em")).cursor[Trofeu]().list(200)
        equipes <- todos.nonEmpty.so(fontes.equipesDe(todos.map(_.eq).distinct))
        escondidas = equipes.filter(_.hideMembers.has(true)).map(_._id).toSet
      yield todos.filterNot(t => escondidas(t.eq))

  // ---- temporadas ----

  def temporadas(eq: TeamId): Fu[List[Temporada]] =
    colls.temporada.find(bdoc("eq" -> eq)).sort(sort.desc("de")).cursor[Temporada]().list(200)

  def temporada(eq: TeamId, id: String): Fu[Option[Temporada]] =
    colls.temporada.one[Temporada](bid(id) ++ bdoc("eq" -> eq))

  def torneiosDe(t: Temporada, etapa: Option[String]): Fu[List[TorneioDaEquipe]] = for
    sel <- seletor(t.eq, Periodo.DaTemporada(t._id, etapa))
    l <- colls.torneio.find(sel).sort(sort.desc("fim")).cursor[TorneioDaEquipe]().list(100)
  yield l

  def campeaoDa(t: Temporada): Fu[Option[Trofeu]] =
    t.encerradaEm.isDefined.so(colls.trofeu.byId[Trofeu](Trofeu.idDaTemporada(t._id)))

  private def novaEtapa(nome: String) = Etapa(ThreadLocalRandom.nextString(6), nome)

  def cria(eq: TeamId, d: TemporadaForm.Dados): Fu[Temporada] =
    val t = Temporada(
      ThreadLocalRandom.nextString(8),
      eq,
      d.nome,
      d.de.toString,
      d.ate.toString,
      d.nomesNovos.map(novaEtapa),
      none
    )
    colls.temporada.insert.one(t).inject(t)

  /* etapa que já tem torneio não pode ser retirada, só renomeada */
  def edita(t: Temporada, d: TemporadaForm.Dados): Funit = for
    comTorneio <- colls.vale.distinctEasy[String, Set]("et", bdoc("tp" -> t._id, "et".exists(true)))
    nomes = d.etapas.map(e => e.id -> e.nome).toMap
    antigas = t.etapas.flatMap: e =>
      nomes.get(e.id).flatten.map(n => e.copy(nome = n)).orElse(Option.when(comTorneio(e.id))(e))
    novo = t.copy(
      nome = d.nome,
      de = d.de.toString,
      ate = d.ate.toString,
      etapas = (antigas ::: d.nomesNovos.map(novaEtapa)).take(TemporadaForm.maxEtapas)
    )
    _ <- colls.temporada.update.one(bid(t._id) ++ bdoc("encerradaEm".exists(false)), novo)
  yield ()

  def apaga(t: Temporada): Fu[Boolean] =
    colls.vale
      .exists(bdoc("tp" -> t._id))
      .flatMap: temTorneio =>
        if temTorneio || !t.aberta then fuFalse
        else colls.temporada.delete.one(bid(t._id)).inject(true)

  /* encerra e entrega o troféu. Falso se ainda há torneio da temporada por acabar. */
  def encerra(t: Temporada): Fu[Boolean] =
    t.aberta.so:
      for
        ids <- colls.vale.primitive[String](bdoc("tp" -> t._id), "_id")
        faltam <- fontes.porAcabar(ids)
        ok = faltam == 0
        _ <- ok.so:
          for
            _ <- registraEncerrados(t.eq, comeco(t.inicio).some)
            _ <- premiaTemporada(t)
            _ <- colls.temporada.updateField(bid(t._id), "encerradaEm", nowInstant)
          yield logger.info(s"${t.eq}: temporada ${t._id} encerrada")
      yield ok

  // ---- "Vale para", no formulário do torneio ----

  /* temporadas abertas das equipes que ligaram o ranking */
  def abertas(eqs: Iterable[TeamId]): Fu[List[Temporada]] =
    eqs.nonEmpty.so:
      for
        ligadas <- colls.config.primitive[TeamId](inIds(eqs) ++ bdoc("ativo" -> true), "_id")
        l <- ligadas.nonEmpty.so:
          colls.temporada
            .find(bdoc("eq".in(ligadas), "encerradaEm".exists(false)))
            .sort(sort.asc("de"))
            .cursor[Temporada]()
            .list(100)
      yield l

  def valeDe(torneio: String): Fu[Option[Vale]] = colls.vale.byId[Vale](torneio)

  def gravaVale(torneio: String, eq: TeamId, valor: String): Funit =
    if valor.isEmpty then colls.vale.delete.one(bid(torneio)).void
    else
      val (tp, et) = valor.split(":", 2) match
        case Array(a, b) => (a, b.some)
        case _ => (valor, none)
      abertas(List(eq)).flatMap:
        _.find(t => t._id == tp && et.forall(e => t.etapa(e).isDefined)).so: t =>
          colls.vale.update.one(bid(torneio), Vale(torneio, eq, t._id, et), upsert = true).void

  // ---- rotina ----

  private val voltas = java.util.concurrent.atomic.AtomicInteger(0)

  private def semDerrubar(oque: String)(f: => Fu[Boolean]): Fu[Boolean] =
    f.recover:
      case e: Exception =>
        logger.error(oque, e)
        false

  /* a cada minuto: vira o mês, encerra temporadas vencidas; a cada 5, confere se faltou algum resultado */
  private[equipeRanking] def rotina(): Funit =
    val confere = voltas.getAndIncrement() % 5 == 0
    for
      configs <- colls.config.list[Config](bdoc("ativo" -> true))
      viradas <- configs.sequentially: c =>
        semDerrubar(s"virada de ${c._id}"):
          for
            _ <- confere.so(registraEncerrados(c._id, nowInstant.minusDays(3).some))
            virou <- fechaMeses(c)
          yield virou
      vencidas <- configs.nonEmpty.so:
        colls.temporada.list[Temporada]:
          bdoc(
            "eq".in(configs.map(_._id)),
            "encerradaEm".exists(false),
            "ate".lt(hoje(nowInstant.minusSeconds(300)).toString)
          )
      _ <- vencidas.sequentially(t => semDerrubar(s"fim da temporada ${t._id}")(encerra(t)))
      _ <- (confere || viradas.exists(identity)).so(recarregaEscudos())
    yield ()

  // ---- moderação e exclusão de conta ----

  /* conta marcada por trapaça: refaz os troféus que ela tinha; o seguinte herda */
  private[equipeRanking] def refazTrofeusDe(user: UserId): Funit = for
    trofeus <- colls.trofeu.list[Trofeu](bdoc("u" -> user))
    _ <- trofeus.sequentiallyVoid: t =>
      t.mes match
        case Some(m) => premiaMes(t.eq, m, exigeMinimo = false)
        case None =>
          colls.temporada
            .byId[Temporada](t._id.stripPrefix(Trofeu.idDaTemporada("")))
            .flatMapz(premiaTemporada(_, exigeMinimo = false))
    _ <- recarregaEscudos()
  yield cache.synchronous().invalidateAll()

  private[equipeRanking] def esquece(user: UserId): Funit = for
    _ <- colls.torneio.update.one(bdoc("r.u" -> user), pull("r" -> bdoc("u" -> user)), multi = true)
    _ <- colls.trofeu.delete.one(bdoc("u" -> user))
    _ <- recarregaEscudos()
  yield ()

  private[equipeRanking] def criaIndices(): Funit =
    def indice(coll: Coll, campos: String*) =
      coll.indexesManager.ensure(Index(campos.map(_ -> IndexType.Ascending))).void
    for
      _ <- indice(colls.torneio, "eq", "fim")
      _ <- indice(colls.torneio, "r.u")
      _ <- indice(colls.temporada, "eq")
      _ <- indice(colls.vale, "tp")
      _ <- indice(colls.trofeu, "u")
    yield ()

case class Painel(campeao: Option[Trofeu], mes: YearMonth, linhas: List[Linha])

final private class EquipeRankingColls(db: lila.db.Db):
  import lila.core.config.CollName
  val config = db(CollName("equipe_ranking"))
  val torneio = db(CollName("equipe_ranking_torneio"))
  val temporada = db(CollName("equipe_ranking_temporada"))
  val vale = db(CollName("equipe_ranking_vale"))
  val trofeu = db(CollName("equipe_ranking_trofeu"))
