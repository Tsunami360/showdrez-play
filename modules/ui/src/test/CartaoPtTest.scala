package lila.ui

import chess.Speed

class CartaoPtTest extends munit.FunSuite:

  test("escudo usa a arte do escudo; ritmo sem escudo, a do torneio"):
    assertEquals(CartaoPt.imagemEscudo(Speed.Bullet), "logo/og-escudo-bullet.jpg")
    assertEquals(CartaoPt.imagemEscudo(Speed.Blitz), "logo/og-escudo-blitz.jpg")
    assertEquals(CartaoPt.imagemEscudo(Speed.Rapid), "logo/og-escudo-rapida.jpg")
    assertEquals(CartaoPt.imagemEscudo(Speed.Classical), CartaoPt.imagemTorneio(Speed.Classical))
