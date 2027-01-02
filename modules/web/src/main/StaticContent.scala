package lila.web

import play.api.libs.json.{ JsArray, Json }
import scalatags.Text.Frag

import lila.common.HTTPRequest
import lila.common.Json.given
import lila.core.config.NetConfig
import lila.core.net.CountryCode

final class StaticContent(net: NetConfig):

  import StaticContent.*

  val robotsTxt = StaticContent.robots

  val manifest = Json.obj(
    "name" -> net.domain,
    "short_name" -> "showdrez", // showdrez-play
    "start_url" -> "/",
    "display" -> "standalone",
    "background_color" -> "#0f0e11",
    "theme_color" -> "#0f0e11",
    "description" -> "Partidas e torneios de xadrez do Showdrez.",
    "icons" -> List(32, 64, 128, 192, 256, 512, 1024).map: size =>
      Json.obj(
        "src" -> s"//${net.domain}/assets/logo/lichess-favicon-$size.png",
        "sizes" -> s"${size}x$size",
        "type" -> "image/png"
      )
    // showdrez-play: sem "related_applications" (os apps do Lichess para celular)
  )

  def appStoreUrl(using req: Req): Url =
    if HTTPRequest.isAndroid(req) then mobileAndroidUrl else mobileIosUrl

  private val swagStoreTlds = Map(
    "US" -> "com",
    "CA" -> "ca",
    "DE" -> "de",
    "FR" -> "fr",
    "UK" -> "co.uk",
    "IT" -> "it",
    "ES" -> "es",
    "NL" -> "nl",
    "PL" -> "pl",
    "BE" -> "be",
    "DK" -> "dk",
    "AU" -> "com.au",
    "IE" -> "ie",
    "NO" -> "no",
    "CH" -> "ch",
    "FI" -> "fi",
    "SE" -> "se",
    "AT" -> "at"
  )
  def swagUrl(countryCode: Option[CountryCode]) = net.domain.isLichessProd.option:
    val tld = swagStoreTlds.getOrElse(countryCode.so(_.value), "net")
    s"https://lichess.myspreadshop.$tld/"

  val variantsJson = JsArray:
    chess.variant.Variant.list.all.map: v =>
      Json.obj(
        "id" -> v.id,
        "key" -> v.key,
        "name" -> v.name
      )

  def legacyQaQuestion(id: Int) =
    val faq = routes.Main.faq.url
    id match
      case 103 => s"$faq#acpl"
      case 258 => s"$faq#marks"
      case 13 => s"$faq#titles"
      case 87 => routes.User.ratingDistribution(PerfKey.blitz).url
      case 110 => s"$faq#name"
      case 29 => s"$faq#titles"
      case 4811 => s"$faq#lm"
      case 216 => routes.Main.app.url
      case 340 => s"$faq#trophies"
      case 6 => s"$faq#ratings"
      case 207 => s"$faq#hide-ratings"
      case 547 => s"$faq#leaving"
      case 259 => s"$faq#trophies"
      case 342 => s"$faq#provisional"
      case 50 => routes.Cms.help.url
      case 46 => s"$faq#name"
      case 122 => s"$faq#marks"
      case _ => faq

  // showdrez-play: sem os dados estruturados da associação Lichess
  val organizationScript: Option[Frag] = none

object StaticContent:

  // showdrez-play: os robôs que só montam a prévia do link nas redes sociais podem ler a página da partida.
  // O Meta-ExternalAgent fica fora de propósito: ele coleta dados para IA, e a prévia é do facebookexternalhit.
  // O Google e os demais continuam fora de /game/. Robô com grupo próprio ignora o grupo "*".
  private val robosDePrevia = List(
    "Twitterbot",
    "facebookexternalhit",
    "TelegramBot",
    "Discordbot",
    "Slackbot",
    "LinkedInBot",
    "WhatsApp"
  )

  val robots: String =
    val fechado = """Disallow: /@/*/download
Disallow: /games/export/
Disallow: /api/
Disallow: /opening/config/
Disallow: /study/search
Disallow: /study/embed/
Disallow: /embed/
Disallow: /video?*
Disallow: /*/video?*
Disallow: /training/of-player
"""
    s"""User-agent: *
Allow: /
Disallow: /game/
${fechado}Allow: /game/export/gif/thumbnail/

${robosDePrevia.map(r => s"User-agent: $r\n").mkString}Allow: /
$fechado"""

  val mobileAndroidId = "org.lichess.mobileV2"
  val mobileAndroidUrl = Url(s"https://play.google.com/store/apps/details?id=$mobileAndroidId")
  val mobileIosUrl = Url("https://apps.apple.com/app/lichess/id1662361230")
  val mobileFdroidUrl = Url(s"https://f-droid.org/packages/$mobileAndroidId")
