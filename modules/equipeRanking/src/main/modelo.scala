package lila.equipeRanking

import java.time.{ LocalDate, YearMonth, ZoneId }

/* showdrez-play: ranking da equipe. Modelos e regras puras; o banco fica em EquipeRankingApi. */

/* fechado: último mês cujo campeão já foi decidido. O escudo em vigor é sempre o desse mês. */
case class Config(_id: TeamId, ativo: Boolean, fechado: String):
  def mesFechado = YearMonth.parse(fechado)

/* p: pontos EM DOBRO (o suíço tem meio ponto); l: colocação; g: partidas */
case class Resultado(u: UserId, p: Int, l: Int, g: Int)

/* cópia do resultado, feita no fim do torneio, só com quem era membro naquele momento:
 * quem sai da equipe perde o registro de membro, então não dá para descobrir isso depois */
case class TorneioDaEquipe(
    _id: String,
    eq: TeamId,
    tipo: String,
    nome: String,
    fim: Instant,
    r: List[Resultado]
)

case class Etapa(id: String, nome: String)

/* de e ate: AAAA-MM-DD, dias de Brasília, os dois inclusive */
case class Temporada(
    _id: String,
    eq: TeamId,
    nome: String,
    de: String,
    ate: String,
    etapas: List[Etapa],
    encerradaEm: Option[Instant]
):
  def inicio = LocalDate.parse(de)
  def fim = LocalDate.parse(ate)
  def aberta = encerradaEm.isEmpty
  def etapa(id: String) = etapas.find(_.id == id)

/* "Vale para": a que temporada (e etapa) um torneio pertence. _id é o id do torneio */
case class Vale(_id: String, eq: TeamId, tp: String, et: Option[String]):
  def valor = et.fold(tp)(e => s"$tp:$e")

/* tipo "mes": chave é AAAA-MM. tipo "temporada": chave é o nome da temporada */
case class Trofeu(
    _id: String,
    tipo: String,
    eq: TeamId,
    eqNome: String,
    u: UserId,
    chave: String,
    em: Instant
):
  def mes: Option[YearMonth] = Option.when(tipo == Trofeu.mes)(YearMonth.parse(chave))

object Trofeu:
  val mes = "mes"
  val temporada = "temporada"
  def idDoMes(eq: TeamId, m: YearMonth) = s"mes:$eq:$m"
  def idDaTemporada(id: String) = s"temporada:$id"

enum Periodo(val chave: String):
  case Mes(m: YearMonth) extends Periodo(s"mes:$m")
  case Ano(a: Int) extends Periodo(s"ano:$a")
  case Geral extends Periodo("geral")
  case DaTemporada(id: String, etapa: Option[String]) extends Periodo(s"temporada:$id:${~etapa}")

case class Linha(user: UserId, torneios: Int, pontos: Int, vitorias: Int, melhor: Int, partidas: Int)

object Regras:

  val fuso = ZoneId.of("America/Sao_Paulo")

  def hoje(agora: Instant): LocalDate = agora.atZone(fuso).toLocalDate
  def mesDe(agora: Instant): YearMonth = YearMonth.from(agora.atZone(fuso))
  def comeco(d: LocalDate): Instant = d.atStartOfDay(fuso).toInstant
  def comeco(m: YearMonth): Instant = comeco(m.atDay(1))

  /* espera 5 minutos depois da meia-noite, para o resultado dos últimos torneios ser gravado */
  def ultimoMesFechavel(agora: Instant): YearMonth = mesDe(agora.minusSeconds(300)).minusMonths(1)

  def mesesAFechar(fechado: YearMonth, agora: Instant): List[YearMonth] =
    val alvo = ultimoMesFechavel(agora)
    Iterator.iterate(fechado.plusMonths(1))(_.plusMonths(1)).takeWhile(!_.isAfter(alvo)).toList

  /* escudo e troféu só valem com pelo menos 5 jogadores diferentes no mês ou na temporada */
  val minimoDeJogadores = 5
  def faltam(linhas: List[Linha]): Int = (minimoDeJogadores - linhas.size).max(0)

  /* exigeMinimo = false ao refazer um troféu já entregue: a marcação do campeão não pode tirá-lo do seguinte */
  def campeao(linhas: List[Linha], exigeMinimo: Boolean): Option[Linha] =
    linhas.headOption.filterNot(_ => exigeMinimo && faltam(linhas) > 0)

  /* fora: contas marcadas por trapaça. Elas somem, e quem ficou atrás sobe nos torneios delas.
   * Desempate: mais torneios vencidos, menos partidas, melhor colocação. */
  def classifica(torneios: List[TorneioDaEquipe], fora: Set[UserId]): List[Linha] =
    torneios
      .flatMap: t =>
        val colocacoesFora = t.r.collect { case r if fora(r.u) => r.l }
        t.r.collect:
          case r if !fora(r.u) => r.copy(l = r.l - colocacoesFora.count(_ < r.l))
      .groupMapReduce(_.u)(r => Linha(r.u, 1, r.p, if r.l == 1 then 1 else 0, r.l, r.g)): (a, b) =>
        Linha(
          a.user,
          a.torneios + b.torneios,
          a.pontos + b.pontos,
          a.vitorias + b.vitorias,
          a.melhor.min(b.melhor),
          a.partidas + b.partidas
        )
      .values
      .toList
      .sortBy(l => (-l.pontos, -l.vitorias, l.partidas, l.melhor, l.user.value))

  def mostraPontos(emDobro: Int): String =
    val inteiro = emDobro / 2
    if emDobro % 2 == 0 then inteiro.toString else if inteiro == 0 then "½" else s"$inteiro½"
