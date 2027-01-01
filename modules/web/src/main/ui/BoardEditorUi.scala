package lila.web
package ui

import chess.format.Fen
import play.api.libs.json.*

import lila.common.Json.given
import lila.ui.*
import lila.ui.ScalatagsTemplate.*

final class BoardEditorUi(helpers: Helpers):
  import helpers.{ *, given }

  def apply(
      fen: Option[Fen.Full],
      positionsJson: JsArray,
      endgamePositionsJson: JsArray
  )(using Context) =
    Page(trans.site.boardEditor.txt())
      .js(
        PageModule(
          "editor",
          jsData(fen) ++ Json.obj("positions" -> positionsJson, "endgamePositions" -> endgamePositionsJson)
        )
      )
      .i18n(_.variant)
      .css("editor")
      .csp(_.withWebAssembly)
      .flag(_.zoom)
      .graph(
        title = tres("Editor de tabuleiro", "Chess board editor", "Editor de tablero"),
        url = routeUrl(routes.Editor.index),
        description = tres(
          "Monte uma posição de xadrez e jogue ou analise a partir dela.",
          "Set up a chess position, then play or analyse from it.",
          "Monta una posición de ajedrez y juega o analiza desde ella."
        )
      ):
        main(id := "board-editor")(
          div(cls := "board-editor")(
            div(cls := "spare"),
            div(cls := "main-board")(chessgroundBoard),
            div(cls := "spare")
          )
        )

  def jsData(fen: Option[Fen.Full] = None)(using ctx: Context) =
    Json
      .obj(
        "baseUrl" -> routeUrl(routes.Editor.index),
        "animation" -> Json.obj("duration" -> ctx.pref.animationMillis),
        "is3d" -> ctx.pref.is3d
      )
      .add("fen" -> fen)
