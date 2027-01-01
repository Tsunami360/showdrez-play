package lila.web
package ui

import play.api.i18n.Lang

import lila.ui.*
import lila.ui.ScalatagsTemplate.*

object OpenGraph:

  // showdrez-play: cartão padrão (WhatsApp, redes sociais). Arte do Daniel (og-lateral-02), 1200×630, JPEG < 300 KB:
  // o WhatsApp falha com imagem pesada. Trocar a arte = substituir o arquivo, com o mesmo nome.
  val tituloPadrao = "Showdrez Play · Xadrez online grátis"
  val descricaoPadrao =
    "Jogue xadrez online grátis: partidas rápidas, torneios em arena e suíço, problemas e jogo contra o computador."
  val imagemPadrao = "logo/og-padrao.jpg"

  def padrao(url: Url) = lila.ui.OpenGraph(tituloPadrao, descricaoPadrao, url)

  private val property = attr("property")

  private def tag(name: String, value: String) =
    meta(property := name, content := value)

  private def ogTag(name: String, value: String) =
    tag(s"og:$name", value)

  def render(graph: lila.ui.OpenGraph, imagemPadraoUrl: Url)(using lang: Lang): List[Frag] =
    import graph.*
    val cartaoLargo = imagemLarga || image.forall(_ == imagemPadraoUrl)
    List(
      "title" -> title,
      "description" -> description,
      "url" -> url.value,
      "type" -> `type`,
      "site_name" -> siteName,
      "locale" -> (if title == tituloPadrao then "pt_BR" else lang.code.replace('-', '_'))
    ).map(ogTag) :::
      List(ogTag("image", (image | imagemPadraoUrl).value)) :::
      cartaoLargo.so:
        val tipo = if (image | imagemPadraoUrl).value.endsWith(".png") then "image/png" else "image/jpeg"
        List("image:type" -> tipo, "image:width" -> "1200", "image:height" -> "630", "image:alt" -> "Showdrez")
          .map(ogTag)
      :::
      List(
        "card" -> (if cartaoLargo then "summary_large_image" else "summary"),
        "title" -> title,
        "description" -> description,
        "image" -> (image | imagemPadraoUrl).value
      ).map((k, v) => meta(name := s"twitter:$k", content := v)) :::
      extra.map(tag)
