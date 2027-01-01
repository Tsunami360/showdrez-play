package lila.core

import _root_.chess.PlayerTitle
import play.api.i18n.Lang

// showdrez-play: sigla brasileira só para quem usa o site em português
class TituloBrTest extends munit.FunSuite:

  private val titulos = List("GM", "IM", "FM", "CM", "NM", "WGM", "WIM", "WFM", "WCM", "WNM", "BOT")
  private def em(l: String) =
    titulos.flatMap(PlayerTitle.get).map(TituloBr.sigla(_)(using Lang(l)))

  test("português: siglas brasileiras"):
    val br = List("GM", "MI", "MF", "CM", "MN", "GMF", "MIF", "MFF", "WCM", "MNF", "BOT")
    assertEquals(em("pt-BR"), br)
    assertEquals(em("pt-PT"), br)

  test("outros idiomas: siglas internacionais"):
    List("en-US", "es-ES", "de-DE").foreach(l => assertEquals(em(l), titulos))
