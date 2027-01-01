package views.base

import lila.app.UiEnv.{ *, given }

def notFound(msg: Option[String])(using Context) =
  Page(msg | tres("Página não encontrada", "Page not found", "Página no encontrada")).css("bits.not-found"):
    main(cls := "not-found page-small box box-pad")(
      header(
        h1("404"),
        div(
          strong(
            tres("Página não encontrada!", "Page not found!", "¡Página no encontrada!")
          ), // showdrez-play: textos em português
          msg.map(em(_)),
          p(
            tres("Volte para a ", "Return to the ", "Vuelve a la "),
            a(href := routes.Lobby.home)(tres("página inicial", "homepage", "página de inicio")),
            span(cls := "or-play")(
              tres(" ou jogue este minijogo", " or play this mini-game", " o juega este minijuego")
            )
          )
        )
      ),
      div(cls := "game")(
        iframe(
          src := staticAssetPath(s"vendor/ChessPursuit/bin-release/index.html"),
          st.frameborder := 0,
          widthA := 400,
          heightA := 500,
          frame.credentialless
        ),
        p(cls := "credits")(
          a(href := "https://github.com/Saturnyn/ChessPursuit")("ChessPursuit"),
          tres(" por cortesia de ", " courtesy of ", " por cortesía de "),
          a(href := "https://github.com/Saturnyn")("Saturnyn")
        )
      )
    )

def notFoundEmbed(msg: Option[String])(using EmbedContext) =
  views.base.embed.site(
    title = msg | tres("Página não encontrada", "Page not found", "Página no encontrada"),
    cssKeys = List("bits.not-found-embed")
  )(
    main(cls := "not-found page-small box box-pad")(
      header(
        h1("404"),
        div(
          strong(tres("Página não encontrada!", "Page not found!", "¡Página no encontrada!")),
          msg.map(em(_))
        )
      )
    )
  )
