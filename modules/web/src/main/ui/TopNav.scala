package lila.web
package ui

import scalalib.model.Days

import lila.ui.*
import lila.ui.ScalatagsTemplate.{ *, given }

final class TopNav(helpers: Helpers):
  import helpers.{ *, given }

  private def linkTitle(url: String, name: Frag)(using ctx: Context) =
    if ctx.blind then h3(name) else a(href := url)(name)

  // showdrez-play: leva à página de apoio do showdrez.com.br (nenhum pagamento aqui dentro); nunca no modo infantil
  private def apoiar(using Context) =
    val rotulo = tres("Apoiar o Showdrez", "Support Showdrez", "Apoyar a Showdrez")
    st.section(cls := "topnav-apoiar")(
      a(href := lobby.urlApoio, targetBlank, title := rotulo, aria.label := rotulo)(
        raw(
          """<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 21s-9.5-5.7-9.5-12A5.2 5.2 0 0 1 12 6.1 5.2 5.2 0 0 1 21.5 9c0 6.3-9.5 12-9.5 12z"/></svg>"""
        ),
        span(cls := "topnav-apoiar__curto")(tres("Apoiar", "Support", "Apoyar")),
        span(cls := "topnav-apoiar__inteiro")(rotulo)
      )
    )

  def apply(seesClassMenu: Boolean, hasDgt: Boolean)(using ctx: Context) =
    st.nav(id := "topnav", cls := "hover")(
      st.section(
        linkTitle(
          "/",
          frag(
            span(cls := "play")(trans.site.play()),
            span(cls := "home")("showdrez") // showdrez-play
          )
        ),
        div(role := "group")(
          if ctx.noBot then a(href := s"${langHref("/")}?any#hook")(trans.site.createLobbyGame())
          else a(href := "/?any#friend")(trans.site.challengeAFriend()),
          Option.when(ctx.noBot):
            frag(
              a(href := langHref(routes.Tournament.home))(trans.arena.arenaTournaments()),
              a(href := langHref(routes.Swiss.home))(trans.swiss.swissTournaments()),
              a(href := langHref(routes.Simul.home))(trans.site.simultaneousExhibitions()),
              hasDgt.option(a(href := routes.DgtCtrl.index)(trans.dgt.dgtBoard()))
            )
        )
      ),
      Option.when(ctx.noBot):
        val puzzleUrl = langHref(routes.Puzzle.home.url)
        st.section(
          linkTitle(puzzleUrl, trans.site.puzzles()),
          div(role := "group")(
            a(href := puzzleUrl)(trans.site.puzzles()),
            a(href := langHref(routes.Puzzle.themes))(trans.puzzle.puzzleThemes()),
            a(href := routes.Puzzle.dashboard(Days(30), "home", none))(trans.puzzle.puzzleDashboard()),
            a(href := langHref(routes.Puzzle.streak))("Puzzle Streak"),
            a(href := langHref(routes.Storm.home))("Puzzle Storm"),
            a(href := langHref(routes.Racer.home))("Puzzle Racer")
          )
        )
      ,
      st.section(
        linkTitle(routes.Learn.index.url, trans.site.learnMenu()),
        div(role := "group")(
          Option.when(ctx.noBot):
            frag(
              a(href := langHref(routes.Learn.index))(trans.site.chessBasics()),
              a(href := langHref(routes.Practice.index))(trans.site.practice()),
              a(href := langHref(routes.Coordinate.home))(trans.coordinates.coordinates())
            )
          ,
          a(href := langHref(routes.Study.allDefault()))(trans.site.studyMenu()),
          // showdrez-play: sem "Professores" (perfis de treinador não são liberados no piloto)
          seesClassMenu.option(a(href := routes.Clas.index)(trans.clas.lichessClasses()))
        )
      ),
      st.section:
        // showdrez-play: sem streamers e biblioteca de vídeos (dependem de Twitch/YouTube e do catálogo do Lichess)
        frag(
          linkTitle(routes.Tv.games.url, trans.site.watch()),
          div(role := "group")(
            a(href := langHref(routes.RelayTour.index()))(trans.broadcast.broadcasts()),
            a(href := langHref(routes.Tv.index))("TV"), // showdrez-play
            a(href := routes.Tv.games)(trans.site.currentGames())
          )
        )
      ,
      st.section(
        linkTitle(routes.User.list.url, trans.site.community()),
        div(role := "group")(
          a(href := routes.User.list)(trans.site.players()),
          ctx.me.map(me => a(href := routes.Relation.following(me.username))(trans.site.friends())),
          a(href := routes.Team.home())(trans.team.teams()),
          ctx.kid.no.option(a(href := routes.ForumCateg.index)(trans.site.forum())),
          ctx.kid.no.option(a(href := langHref(routes.Ublog.communityAll()))(trans.site.blog()))
        )
      ),
      st.section(
        linkTitle(routes.UserAnalysis.index.url, trans.site.tools()),
        div(role := "group")(
          a(href := routes.UserAnalysis.index)(trans.site.analysis()),
          // showdrez-play: sem "Aberturas" (dependem do lila-openingexplorer, que não está instalado)
          a(href := routes.Editor.index)(trans.site.boardEditor()),
          a(href := routes.Importer.importGame)(trans.site.importGame()),
          a(href := routes.Search.index())(trans.search.advancedSearch())
        )
      ),
      ctx.kid.no.option(apoiar)
    )
