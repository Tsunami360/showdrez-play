package lila.relay
package ui

import lila.core.LightUser
import lila.ui.*
import lila.ui.ScalatagsTemplate.{ *, given }

final class RelayMenuUi(helpers: Helpers):
  import helpers.{ *, given }
  import trans.broadcast as trc

  def apply(menu: String, by: Option[LightUser] = none)(using ctx: Context): Tag =
    lila.ui.bits.pageMenuSubnav(
      a(href := routes.RelayTour.index(), cls := menu.activeO("index"))(trc.broadcasts()),
      ctx.me
        .filter(_ => Granter.opt(_.CriarTransmissao))
        .map: me => // showdrez-play
          a(
            href := routes.RelayTour.by(me.username, 1),
            cls := (menu == "new" || by.exists(_.is(me))).option("active")
          ):
            trc.myBroadcasts()
      ,
      by.filterNot(ctx.is)
        .map: user =>
          a(href := routes.RelayTour.by(user.name, 1), cls := "active")(
            user.name,
            " ",
            trc.broadcasts()
          ),
      a(href := routes.RelayTour.pager("subscribed"), cls := menu.activeO("subscribed"))(
        trc.subscribedBroadcasts()
      ),
      a(href := routes.RelayTour.calendar, cls := menu.activeO("calendar"))(trc.broadcastCalendar()),
      a(href := routes.RelayTour.help, cls := menu.activeO("help"))(trc.aboutBroadcasts()),
      Granter
        .opt(_.StudyAdmin)
        .option:
          frag(
            div(cls := "sep"),
            a(href := routes.RelayTour.pager("all-private"), cls := menu.activeO("allPrivate"))(
              tres("Transmissões privadas", "Private Broadcasts", "Transmisiones privadas")
            ),
            a(href := routes.RelayTour.pager("non-official"), cls := menu.activeO("nonOfficial"))(
              tres("Transmissões não oficiais", "Non-Official Broadcasts", "Transmisiones no oficiales")
            ),
            a(href := routes.RelayTour.autorizados, cls := menu.activeO("autorizados"))(
              tres("Autorizar organizadores", "Authorize organizers", "Autorizar organizadores")
            )
          )
      ,
      div(cls := "sep"),
      a(cls := menu.active("players"), href := routes.Fide.index())(trc.fidePlayers()),
      a(cls := menu.active("federations"), href := routes.Fide.federations(1))(
        trc.fideFederations()
      )
    )
