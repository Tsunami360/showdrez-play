package views.title

import lila.app.UiEnv.{ *, given }
import lila.mod.IpRender.RenderIp
import lila.title.TitleRequest

lazy val ui = lila.title.ui.TitleUi(helpers)(picfitUrl)
lazy val modUi = lila.title.ui.TitleModUi(helpers)(ui)

object mod:

  def queue(
      reqs: List[TitleRequest],
      treinadores: List[TitleRequest],
      scores: lila.report.Room.Scores,
      pending: lila.report.ui.PendingCounts
  )(using Context, Me) =
    views.report.ui.list.layout("Títulos e selos", "title", scores, pending)(views.mod.ui.reportMenu):
      modUi.queue(reqs, treinadores)

  def show(req: TitleRequest, similar: List[TitleRequest], data: ModData)(using Context) =
    val modZone =
      given RenderIp = data.renderIp
      frag(
        div(cls := "mod-zone mod-zone-full none"),
        views.user.mod.otherUsers(data.user, data.logins, appeals = Nil)(
          cls := "mod-zone communication__logins"
        )
      )
    val fide = data.fide.map: player =>
      frag(
        a(href := routes.Fide.show(player.id, player.slug))(
          strong(player.id),
          " ",
          player.title.fold(strong("sem título"))(userTitleTag), // showdrez-play
          " ",
          player.name
        ),
        p(player.ratingsStr),
        p("Ano de nascimento: ", player.year.fold("desconhecido")(_.toString))
      )
    modUi.show(req, data.user, fide, similar, modZone)

  case class ModData(
      mod: Me,
      user: User,
      fide: Option[lila.fide.FidePlayer],
      logins: lila.security.UserLogins.TableData[lila.mod.UserWithModlog],
      renderIp: RenderIp
  )
