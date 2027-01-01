package lila.core.i18n

import play.api.i18n.Lang

// showdrez-play
class AvisosTest extends munit.FunSuite:

  private def em(l: String)(msg: String) = Avisos(msg)(using Translate(null, Lang(l)))

  test("aviso fixo"):
    assertEquals(em("pt-BR")("Selo removido."), "Selo removido.")
    assertEquals(em("en-US")("Código de entrada incorreto"), "Wrong entry code")
    assertEquals(em("es-ES")("Código de entrada incorreto"), "Código de entrada incorrecto")
    assertEquals(em("de-DE")("Código de entrada incorreto"), "Wrong entry code")

  test("aviso com valor no meio"):
    assertEquals(em("en-US")("A imagem passa de 6 MB."), "The image is larger than 6 MB.")
    assertEquals(em("es-ES")("Escolha uma destas opções: 1, 2"), "Elige una de estas opciones: 1, 2")

  test("sem tradução, sai como está"):
    assertEquals(em("en-US")("error.required"), "error.required")
