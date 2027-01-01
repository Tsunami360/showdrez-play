package lila.web
package ui

import play.api.libs.json.Json

import lila.ui.*
import lila.ui.ScalatagsTemplate.*

final class LearnUi(helpers: Helpers):
  import helpers.{ *, given }
  import trans.learn as trl

  def apply(data: Option[play.api.libs.json.JsValue])(using ctx: Context) =
    Page(s"${trl.learnChess.txt()} - ${trl.byPlaying.txt()}")
      .js:
        PageModule(
          "learn",
          Json.obj(
            "data" -> data,
            "pref" -> Json.obj(
              "coords" -> ctx.pref.coords,
              "destination" -> ctx.pref.destination,
              "is3d" -> ctx.pref.is3d
            )
          )
        )
      .css("learn")
      .css(ctx.blind.option("round.nvui"))
      .i18n(_.learn)
      .i18nOpt(ctx.speechSynthesis, _.nvui)
      .js(ctx.blind.option(Esm("learn.nvui")))
      .graph(
        title = tres("Aprenda xadrez jogando", "Learn chess by playing", "Aprende ajedrez jugando"),
        description = tres(
          "Não sabe muito de xadrez? Ótimo! Aprenda a jogar se divertindo.",
          "You don't know much about chess? Excellent! Let's have fun and learn to play chess!",
          "¿No sabes mucho de ajedrez? ¡Genial! Aprende a jugar divirtiéndote."
        ),
        url = routeUrl(routes.Learn.index)
      )
      .hrefLangs(lila.ui.LangPath(routes.Learn.index))
      .flag(_.zoom):
        main(id := "learn-app")
