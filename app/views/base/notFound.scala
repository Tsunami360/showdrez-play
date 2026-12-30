package views.base

import lila.app.UiEnv.{ *, given }

def notFound(msg: Option[String]) =
  Page(msg | "Página não encontrada").css("bits.not-found"):
    main(cls := "not-found page-small box box-pad")(
      header(
        h1("404"),
        div(
          strong("Página não encontrada!"), // showdrez-play: textos em português
          msg.map(em(_)),
          p(
            "Volte para a ",
            a(href := routes.Lobby.home)("página inicial"),
            span(cls := "or-play")(" ou jogue este minijogo")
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
          " por cortesia de ",
          a(href := "https://github.com/Saturnyn")("Saturnyn")
        )
      )
    )

def notFoundEmbed(msg: Option[String])(using EmbedContext) =
  views.base.embed.site(title = msg | "Página não encontrada", cssKeys = List("bits.not-found-embed"))(
    main(cls := "not-found page-small box box-pad")(
      header(
        h1("404"),
        div(
          strong("Página não encontrada!"),
          msg.map(em(_))
        )
      )
    )
  )
