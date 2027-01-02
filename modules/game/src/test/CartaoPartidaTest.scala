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
    val json = em("pt")(jogo(Status.Cheat, Color.White.some)).json
    assertEquals((json \ "detalhe").as[String], "")
    assertEquals((json \ "resultado").as[String], "fulano venceu")

  test("o endereço da imagem muda a cada lance e quando acaba"):
    assertEquals(em("pt")(jogo(Status.Started, plies = 24)).versao, "24")
    assertEquals(em("pt")(jogo(Status.Resign, Color.White.some, 24)).versao, "24f")

  test("cartão de partida em andamento e terminada"):
    val vivo = em("pt")(jogo(Status.Started)).json
    assertEquals((vivo \ "aoVivo").as[String], "AO VIVO")
    assertEquals((vivo \ "white" \ "placar").as[String], "")
    val fim = em("pt")(jogo(Status.Mate, Color.Black.some)).json
    assertEquals((fim \ "aoVivo").toOption, None)
    assertEquals((fim \ "black" \ "placar").as[String], "1")
    assertEquals((fim \ "black" \ "titulo").as[String], "MN")
    assertEquals((fim \ "black" \ "venceu").as[Boolean], true)
