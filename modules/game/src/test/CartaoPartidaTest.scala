package lila.game

import chess.format.Fen
import chess.variant.Standard
import chess.{ ByColor, Clock, Color, Game as ChessGame, PlayerTitle, Ply, Position, Rated, Status }

import lila.core.LightUser
import lila.core.game.{ Game, Player, Source, newGame }
import lila.core.i18n.Translate
import lila.core.id.GamePlayerId
import lila.core.userId.{ UserId, UserName }

// As mesmas frases são conferidas no navegador em ui/lib/tests/compartilhar.test.ts
class CartaoPartidaTest extends munit.FunSuite:

  private val ciclano =
    LightUser.fallback(UserName("ciclano")).copy(title = PlayerTitle.get("NM"))
  private given LightUser.GetterSync = LightUser.GetterSync: id =>
    if id == ciclano.id then ciclano.some else LightUser.fallback(UserName(id.value)).some

  private def jogo(
      status: Status,
      vence: Option[Color] = None,
      plies: Int = 30,
      anonimos: Boolean = false,
      fen: Fen.Full = Fen.initial
  ): Game =
    val g = newGame(
      ChessGame(
        position = Position(Standard, fen.some),
        sans = Vector.empty,
        clock = Clock(Clock.LimitSeconds(600), Clock.IncrementSeconds(0)).some,
        ply = Ply(plies),
        startedAtPly = Ply(0)
      ),
      ByColor: c =>
        Player(
          GamePlayerId("abcd"),
          c,
          aiLevel = none,
          userId = (!anonimos).option(UserId(c.fold("fulano", "ciclano"))),
          rating = (!anonimos).option(chess.IntRating(c.fold(1500, 1620))),
          isWinner = vence.map(_ == c)
        ),
      rated = Rated.No,
      source = Source.Api,
      pgnImport = none
    ).sloppy
    g.copy(status = status)

  private def em(lang: String)(g: Game) =
    given Translate = Translate(null, CartaoPartida.lang(lang.some))
    CartaoPartida(g)

  private val tema = CartaoPartida.Tema("brown", "merida")

  test("mate, nos três idiomas"):
    val g = jogo(Status.Mate, Color.Black.some)
    assertEquals(em("pt")(g).titulo, "fulano (1500) × MN ciclano (1620)")
    assertEquals(em("en")(g).titulo, "fulano (1500) × NM ciclano (1620)")
    assertEquals(
      em("pt")(g).descricao,
      "ciclano venceu por xeque-mate em 15 lances · Rápida 10+0 · Showdrez Play"
    )
    assertEquals(
      em("en")(g).descricao,
      "ciclano won by checkmate in 15 moves · Rapid 10+0 · Showdrez Play"
    )
    assertEquals(
      em("es")(g).descricao,
      "ciclano ganó por jaque mate en 15 jugadas · Rápida 10+0 · Showdrez Play"
    )

  test("tempo, abandono, empate, em andamento, cancelada"):
    def frase(g: Game) = em("pt")(g).descricao.takeWhile(_ != '·').trim
    assertEquals(frase(jogo(Status.Outoftime, Color.White.some)), "fulano venceu por tempo em 15 lances")
    assertEquals(frase(jogo(Status.Resign, Color.White.some, 1)), "fulano venceu por abandono em 1 lance")
    assertEquals(frase(jogo(Status.Stalemate)), "Empate por afogamento em 15 lances")
    assertEquals(frase(jogo(Status.Draw)), "Empate em 15 lances")
    assertEquals(frase(jogo(Status.Aborted, plies = 1)), "Partida cancelada")
    assertEquals(
      em("pt")(jogo(Status.Started, plies = 24)).descricao,
      "Ao vivo · 12 lances · Rápida 10+0 · Showdrez Play"
    )

  test("dois anônimos: vence a cor"):
    assertEquals(
      em("pt")(jogo(Status.Mate, Color.White.some, anonimos = true)).descricao.takeWhile(_ != '·').trim,
      "As brancas venceram por xeque-mate em 15 lances"
    )

  test("trapaça não vai no link"):
    val json = em("pt")(jogo(Status.Cheat, Color.White.some)).json(tema)
    assertEquals((json \ "detalhe").as[String], "")
    assertEquals((json \ "resultado").as[String], "fulano venceu")

  test("o endereço da imagem muda a cada lance e quando acaba"):
    assertEquals(em("pt")(jogo(Status.Started, plies = 24)).versao, "24")
    assertEquals(em("pt")(jogo(Status.Resign, Color.White.some, 24)).versao, "24f")

  test("cartão de partida em andamento e terminada"):
    val vivo = em("pt")(jogo(Status.Started)).json(tema)
    assertEquals((vivo \ "aoVivo").as[String], "AO VIVO")
    assertEquals((vivo \ "white" \ "placar").as[String], "")
    val fim = em("pt")(jogo(Status.Mate, Color.Black.some)).json(tema)
    assertEquals((fim \ "aoVivo").toOption, None)
    assertEquals((fim \ "black" \ "placar").as[String], "1")
    assertEquals((fim \ "black" \ "titulo").as[String], "MN")
    assertEquals((fim \ "black" \ "venceu").as[Boolean], true)

  test("sem relógio não é por correspondência"):
    val g = jogo(Status.Started)
    val sem = g.copy(chess = g.chess.copy(clock = none))
    assertEquals(em("pt")(sem).ritmo, "Sem relógio")
    assertEquals(em("en")(sem).ritmo, "No clock")
    assertEquals(em("es")(sem).ritmo, "Sin reloj")
    assertEquals(
      em("pt")(sem.copy(daysPerTurn = scalalib.model.Days(3).some)).ritmo,
      "Por correspondência"
    )

  test("tema: o do pedido vai ao gerador"):
    val json = em("pt")(jogo(Status.Started)).json(tema)
    assertEquals((json \ "theme").as[String], "brown")
    assertEquals((json \ "piece").as[String], "merida")

  test("tema sem parâmetro: vencedor, ou brancas, ou quem tem conta"):
    def dono(g: Game) = CartaoPartida.donoDoTema(g).map(_.value)
    assertEquals(dono(jogo(Status.Mate, Color.Black.some)), "ciclano".some)
    assertEquals(dono(jogo(Status.Mate, Color.White.some)), "fulano".some)
    assertEquals(dono(jogo(Status.Draw)), "fulano".some)
    assertEquals(dono(jogo(Status.Started)), "fulano".some)
    assertEquals(dono(jogo(Status.Mate, Color.White.some, anonimos = true)), none)
    val soPretas = jogo(Status.Mate, Color.White.some)
    assertEquals(
      dono(
        soPretas.copy(players = soPretas.players.map(p => if p.color.white then p.copy(userId = none) else p))
      ),
      "ciclano".some
    )
