package lila.tv
package ui

import play.api.libs.json.{ JsObject, Json }

import lila.common.ClientName
import lila.core.i18n.Translate
import lila.game.ui.GameUi
import lila.ui.*
import lila.ui.ScalatagsTemplate.{ *, given }

final class TvUi(helpers: lila.ui.Helpers)(
    gameUi: GameUi,
    tournamentLink: TourId => (Translate, ClientName) ?=> Tag
):
  import helpers.{ *, given }

  extension (channel: Tv.Channel)
    private def translate(using Context): String =
      (channel.speed.map(_.key) orElse channel.variant.map(_.key))
        .flatMap(k => PerfKey(k.toString))
        .map(_.perfTrans)
        .getOrElse:
          channel match
            case Tv.Channel.Computer => trans.site.computer.txt()
            case _ => channel.name

  def index(
      channel: Tv.Channel,
      champions: Tv.Champions,
      pov: Pov,
      data: JsObject,
      cross: Option[lila.game.Crosstable.WithMatchup],
      history: List[Pov]
  )(page: Page)(roundApp: Tag)(using Context, ClientName) =
    page
      .js(PageModule("round", Json.obj("data" -> data)))
      .css("bits.tv.single")
      .graph(
        title = s"Showdrez TV • ${channel.name}",
        description = tres(
          "Assista ao vivo às partidas de xadrez do Showdrez Play.",
          "Watch live chess games on Showdrez Play.",
          "Mira en vivo las partidas de ajedrez de Showdrez Play."
        ),
        url =
          routeUrl(if channel == Tv.Channel.Best then routes.Tv.index else routes.Tv.onChannel(channel.key))
      )
      .flag(_.zen)
      .hrefLangs(lila.ui.LangPath(routes.Tv.index)):
        main(cls := "round tv-single")(
          st.aside(cls := "round__side")(
            side.meta(pov),
            side.channels(channel, champions, _.tvCall)
          ),
          roundApp,
          div(cls := "round__underboard")(
            gameUi.crosstable.option(cross, pov.game),
            div(cls := "tv-history")(
              h2(trans.site.previouslyOnLichessTV()),
              div(cls := "now-playing"):
                history.map(gameUi.mini(_))
            )
          )
        )

  // showdrez-play: o que aparece na TV e em "partidas atuais" quando ninguém está jogando
  def vazia(channel: Tv.Channel, champions: Tv.Champions)(using Context) =
    Page(s"${channel.translate} • TV")
      .css("bits.tv.games")
      .hrefLangs(lila.ui.LangPath(routes.Tv.index)):
        main(cls := "page-menu tv-games")(
          st.aside(cls := "page-menu__menu")(side.channels(channel, champions, _.tvCall)),
          div(cls := "page-menu__content box box-pad tv-vazia")(avisoVazio)
        )

  private def avisoVazio(using Context) = frag(
    iconTag(Icon.AnalogTv),
    h1(tres("Nenhuma partida ao vivo agora.", "No live games right now.", "No hay partidas en vivo ahora.")),
    p(tres("Que tal jogar uma?", "How about playing one?", "¿Qué tal si juegas una?")),
    a(cls := "button button-fat", href := langHref("/"))(tres("Jogar agora", "Play now", "Jugar ahora"))
  )

  def games(channel: Tv.Channel, povs: List[Pov], champions: Tv.Champions)(using Context) =
    Page(s"${channel.translate} • ${trans.site.currentGames.txt()}")
      .css("bits.tv.games")
      .js(Esm("bits.tvGames")):
        main(
          cls := "page-menu tv-games",
          dataRel := routeUrl(routes.Tv.gameChannelReplacement(channel.key, GameId("gameId"), Nil))
        )(
          st.aside(cls := "page-menu__menu"):
            side.channels(channel, champions, _.gamesCall)
          ,
          if povs.isEmpty then div(cls := "page-menu__content box box-pad tv-vazia")(avisoVazio)
          else
            div(cls := "page-menu__content now-playing"):
              povs.map(gameUi.mini(_))
        )

  object side:

    private val separator = " • "

    def meta(pov: Pov)(using Context, ClientName): Frag =
      import pov.*
      div(cls := "game__meta")(
        st.section(
          div(cls := "game__meta__infos", dataIcon := gameUi.gameIcon(game))(
            div(cls := "header")(
              div(cls := "setup")(
                gameUi.widgets.showClock(game),
                separator,
                ratedName(game.rated),
                separator,
                variantLink(game.variant, game.perfKey, shortName = true)
              )
            )
          ),
          div(cls := "game__meta__players"):
            game.players.mapList: p =>
              div(cls := s"player color-icon is ${p.color.name} text"):
                playerLink(p, withOnline = false, withDiff = true, withBerserk = true)
        ),
        game.tournamentId.map: tourId =>
          st.section(cls := "game__tournament-link"):
            tournamentLink(tourId)
      )

    def channels(channel: Tv.Channel, champions: Tv.Champions, call: Tv.Channel => Call)(using
        Context
    ): Frag =
      lila.ui.bits.subnav:
        Tv.Channel.list.map: c =>
          a(
            href := call(c),
            cls := List("tv-channel" -> true, c.key -> true, "active" -> (c == channel))
          ):
            span(dataIcon := c.icon):
              span(
                strong(c.translate),
                span(cls := "champion")(
                  champions
                    .get(c)
                    .fold[Frag](raw(" - ")): p =>
                      frag(
                        p.user.title
                          .fold[Frag](p.user.name)(t => frag(lila.core.TituloBr.sigla(t), nbsp, p.user.name)),
                        ratingTag(
                          " ",
                          p.rating
                        )
                      )
                )
              )

    def sides(
        pov: Pov,
        cross: Option[lila.game.Crosstable.WithMatchup]
    )(using Context) =
      div(cls := "sides"):
        cross.map:
          gameUi.crosstable(_, pov.gameId.some)
