package lila.coordinate
package ui

import play.api.libs.json.Json

import lila.ui.*
import lila.ui.ScalatagsTemplate.*

final class CoordinateUi(helpers: Helpers):
  import helpers.{ *, given }

  def show(scoreOption: Option[Score])(using Context) =
    Page(trans.coordinates.coordinateTraining.txt())
      .css("coordinateTrainer")
      .css("voice")
      .i18n(_.coordinates, _.storm, _.study)
      .i18n(_.voiceCommands)
      .js(pageModule(scoreOption))
      .csp(_.withWebAssembly)
      .graph(
        title = tres(
          "Treino de coordenadas do tabuleiro",
          "Chess board coordinates trainer",
          "Entrenamiento de coordenadas del tablero"
        ),
        url = routeUrl(routes.Coordinate.home),
        description = tres(
          "Aprenda as casas do tabuleiro: o nome da casa aparece e você clica nela o mais rápido que puder.",
          "Learn the board squares: a square name appears and you click on it as fast as you can.",
          "Aprende las casillas del tablero: aparece el nombre de la casilla y haces clic en ella lo más rápido que puedas."
        )
      )
      .hrefLangs(LangPath(routes.Coordinate.home))
      .flag(_.zoom)
      .flag(_.zen)
      .body(preload)

  private val preload = main(id := "trainer")(
    div(cls := "trainer")(
      div(cls := "side"),
      div(cls := "main-board")(chessgroundBoard),
      div(cls := "table"),
      div(cls := "progress")
    )
  )

  private def pageModule(scoreOption: Option[lila.coordinate.Score])(using ctx: Context) =
    PageModule(
      "coordinateTrainer",
      Json.obj(
        "resizePref" -> ctx.pref.resizeHandle,
        "is3d" -> ctx.pref.is3d,
        "scores" -> Json.obj(
          "findSquare" -> Json.obj(
            "white" -> (scoreOption.so(_.white): List[Int]),
            "black" -> (scoreOption.so(_.black): List[Int])
          ),
          "nameSquare" -> Json.obj(
            "white" -> (scoreOption.so(_.whiteNameSquare): List[Int]),
            "black" -> (scoreOption.so(_.blackNameSquare): List[Int])
          )
        )
      )
    ).some
