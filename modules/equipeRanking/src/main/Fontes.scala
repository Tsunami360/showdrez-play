package lila.equipeRanking

import reactivemongo.api.bson.*

import lila.db.dsl.{ *, given }

/* showdrez-play: o ÚNICO lugar que conhece as coleções do lila (equipes, arenas e suíços). Só leitura.
 * Se uma atualização do Lichess mudar o formato delas, é aqui que se ajusta. */
final private class Fontes(db: lila.db.Db)(using Executor):

  import lila.core.config.CollName
  import Fontes.*

  private val equipes = db(CollName("team"))
  private val membros = db(CollName("team_member"))
  private val arenas = db(CollName("tournament2"))
  private val arenaResultados = db(CollName("tournament_leaderboard"))
  private val suicos = db(CollName("swiss"))
  private val suicoJogadores = db(CollName("swiss_player"))
  private val suicoPartidas = db(CollName("swiss_pairing"))

  private given BSONDocumentReader[Equipe] = Macros.reader

  def equipe(id: TeamId): Fu[Option[Equipe]] = equipes.one[Equipe](bid(id))
  def equipesDe(ids: Iterable[TeamId]): Fu[List[Equipe]] = equipes.list[Equipe](inIds(ids))

  private def membrosEm(eq: TeamId, users: Iterable[UserId], quando: Instant): Fu[Set[UserId]] =
    users.nonEmpty.so:
      membros
        .primitive[UserId](inIds(users.map(u => s"$u@$eq")) ++ bdoc("date".lte(quando)), "user")
        .dmap(_.toSet)

  // confronto entre equipes não é torneio de uma equipe só
  private val semConfronto = bdoc("teamBattle".exists(false))

  private def fimDaArena(d: Bdoc): Option[Instant] = for
    comeco <- d.getAsOpt[Instant]("startsAt")
    minutos <- d.int("minutes")
  yield comeco.plusSeconds(minutos * 60L)

  def arena(id: String): Fu[Option[TorneioDaEquipe]] =
    arenas
      .one[Bdoc](bid(id) ++ bdoc("status" -> arenaEncerrada) ++ semConfronto)
      .flatMapz: d =>
        val dados = for
          eq <- d.child("conditions").flatMap(_.child("teamMember")).flatMap(_.getAsOpt[TeamId]("teamId"))
          nome <- d.string("name")
          fim <- fimDaArena(d)
        yield (eq, nome, fim)
        dados.so: (eq, nome, fim) =>
          for
            docs <- arenaResultados.list[Bdoc](bdoc("t" -> id))
            todos = docs.flatMap: r =>
              for
                u <- r.getAsOpt[UserId]("u")
                s <- r.int("s")
                l <- r.int("r")
                g <- r.int("g")
              yield Resultado(u, s * 2, l, g)
            ms <- membrosEm(eq, todos.map(_.u), fim)
          yield monta(id, eq, "arena", nome, fim, todos, ms)

  def suico(id: String): Fu[Option[TorneioDaEquipe]] =
    suicos
      .one[Bdoc](bid(id) ++ bdoc("finishedAt".exists(true)))
      .flatMapz: d =>
        val dados = for
          eq <- d.getAsOpt[TeamId]("teamId")
          nome <- d.string("name")
          fim <- d.getAsOpt[Instant]("finishedAt")
        yield (eq, nome, fim)
        dados.so: (eq, nome, fim) =>
          for
            jogadores <- suicoJogadores
              .find(bdoc("s" -> id))
              .sort(bdoc("c" -> -1))
              .cursor[Bdoc]()
              .listAll()
            partidas <- suicoPartidas.list[Bdoc](bdoc("s" -> id, "f".neq(true)))
            porJogador = partidas
              .flatMap(p => ~p.getAsOpt[List[UserId]]("p"))
              .groupMapReduce(identity)(_ => 1)(_ + _)
            todos = jogadores.zipWithIndex.flatMap: (j, i) =>
              for
                u <- j.getAsOpt[UserId]("u")
                p <- j.int("p") // o lila já grava os pontos do suíço em dobro
                g = porJogador.getOrElse(u, 0)
                if g > 0 || p > 0 // inscrito que não jogou nada não participou
              yield Resultado(u, p, i + 1, g)
            ms <- membrosEm(eq, todos.map(_.u), fim)
          yield monta(id, eq, "suico", nome, fim, todos, ms)

  private def monta(
      id: String,
      eq: TeamId,
      tipo: String,
      nome: String,
      fim: Instant,
      todos: List[Resultado],
      membros: Set[UserId]
  ) =
    val r = todos.filter(x => membros(x.u))
    Option.when(r.nonEmpty)(TorneioDaEquipe(id, eq, tipo, nome, fim, r))

  /* torneios da equipe encerrados desde então (None: todos) */
  def encerrados(eq: TeamId, desde: Option[Instant]): Fu[List[(String, String)]] =
    val inicioArena = desde.so(d => bdoc("startsAt".gte(d.minusSeconds(86400))))
    val fimSuico = desde.fold(bdoc("finishedAt".exists(true)))(d => bdoc("finishedAt".gte(d)))
    for
      a <- arenas.primitive[String](
        bdoc("forTeams" -> eq, "status" -> arenaEncerrada) ++ semConfronto ++ inicioArena,
        "_id"
      )
      s <- suicos.primitive[String](bdoc("teamId" -> eq) ++ fimSuico, "_id")
    yield a.map("arena" -> _) ::: s.map("suico" -> _)

  /* arena que já deveria ter acabado antes dessa hora, mas o servidor ainda não encerrou */
  def arenaAtrasada(eq: TeamId, antesDe: Instant): Fu[Boolean] =
    arenas
      .list[Bdoc](bdoc("forTeams" -> eq, "status" -> arenaEmAndamento) ++ semConfronto)
      .map(_.flatMap(fimDaArena).exists(_.isBefore(antesDe)))

  /* dentre esses torneios, quantos ainda vão acontecer ou estão acontecendo */
  def porAcabar(ids: List[String]): Fu[Int] =
    ids.nonEmpty.so:
      for
        a <- arenas.countSel(inIds(ids) ++ bdoc("status".lt(arenaEncerrada)))
        s <- suicos.countSel(inIds(ids) ++ bdoc("finishedAt".exists(false)))
      yield a + s

private object Fontes:
  val arenaEmAndamento = 20
  val arenaEncerrada = 30

  case class Equipe(
      _id: TeamId,
      name: String,
      enabled: Boolean,
      hideMembers: Option[Boolean],
      ofClas: Option[Boolean]
  ):
    def publica = enabled && !hideMembers.has(true) && !ofClas.has(true)
