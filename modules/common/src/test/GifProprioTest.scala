package lila.common

class GifProprioTest extends munit.FunSuite:

  test("tema que o gerador não conhece vira o padrão do site"):
    assertEquals(GifProprio.tabuleiro("maple"), "maple")
    assertEquals(GifProprio.tabuleiro("chessboart"), "purple")
    assertEquals(GifProprio.peca("merida"), "merida")
    assertEquals(GifProprio.peca("minimal-warmth"), "cburnett")

  test("mesma partida, mesma chave"):
    assertEquals(GifProprio.chave("a"), GifProprio.chave("a"))
    assertNotEquals(GifProprio.chave("a"), GifProprio.chave("b"))
    assertEquals(GifProprio.chave("á").length, 64)
