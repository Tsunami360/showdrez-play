package lila.swiss
package ui

import play.api.libs.json.*
import scalalib.paginator.Paginator

import lila.common.Json.given
import lila.common.String.html.markdownLinksOrRichText
import lila.core.config.NetDomain
import lila.core.team.LightTeam
import lila.gathering.Condition.WithVerdicts
import lila.gathering.ui.GatheringUi
import lila.ui.*
import lila.ui.ScalatagsTemplate.{ *, given }

final class SwissShowUi(helpers: Helpers, ui: SwissBitsUi, gathering: GatheringUi)(using NetDomain):
  import helpers.{ *, given }

  private def fullName(s: Swiss, t: LightTeam) = s"${s.name} • ${t.name}"

  def apply(
      s: Swiss,
      team: LightTeam,
      verdicts: WithVerdicts,
      data: play.api.libs.json.JsObject,
      chatOption: Option[(JsObject, Frag)],
      streamers: Frag,
      topo: Frag = emptyFrag // showdrez-play: faixa do organizador
  )(using ctx: Context): Page =
    val isDirector = ctx.is(s.createdBy)
    val hasScheduleInput = isDirector && s.settings.manualRounds && s.isNotFinished
    basePage(s, team)
      .css(hasScheduleInput.option("bits.flatpickr"))
      .js(hasScheduleInput.option(Esm("bits.flatpickr")))
      .js(
        PageModule(
          "swiss",
          Json
            .obj(
              "data" -> data,
              "userId" -> ctx.userId,
              "chat" -> chatOption._1F,
              "showRatings" -> ctx.pref.showRatings
            )
            .add("schedule" -> hasScheduleInput)
        )
      ):
        main(cls := "swiss")(
          st.aside(cls := "swiss__side")(
            side(s, verdicts, streamers, chatOption._2F, topo)
          ),
          div(cls := "swiss__main")(div(cls := "box"))
        )

  def restricted(s: Swiss, team: LightTeam)(using ctx: Context): Page =
    basePage(s, team):
      main(cls := "swiss")(
        st.aside(cls := "swiss__side")(
          side(s, WithVerdicts(Nil), emptyFrag, none)
        ),
        div(cls := "swiss__main"):
          div(cls := "box")(
            div(cls := "swiss__main__header")(h1(s.name)),
            s.winnerId.map: winnerId =>
              p(cls := "box__pad")(
                trans.arena.tournamentWinners(),
                ":  ",
                userIdLink(winnerId.some)
              )
          )
      )

  private def basePage(s: Swiss, team: LightTeam)(using Translate) =
    Page(fullName(s, team))
      .css("swiss.show")
      .i18n(_.swiss, _.team)
      .graph:
        OpenGraph(
          title = s"${fullName(s, team)} • ${s.clock.show}${s.variant.exotic.so(s" ${s.variant.name}")}",
          url = routeUrl(routes.Swiss.show(s.id)),
          description = tres(
            s"Torneio suíço • ${team.name}, ${lila.ui.CartaoPt.dataHora(s.startsAt)}. ",
            s"Swiss tournament • ${team.name}, ${lila.ui.CartaoPt.dataHora(s.startsAt)}. ",
            s"Torneo suizo • ${team.name}, ${lila.ui.CartaoPt.dataHora(s.startsAt)}. "
          ) +
            s"${lila.ui.CartaoPt.rodadas(s.settings.nbRounds)}. " +
            s.winnerId.fold(s"${lila.ui.CartaoPt.jogadores(s.nbPlayers)}."): winnerId =>
              tres(
                s"Campeão: ${titleNameOrId(winnerId)}.",
                s"Winner: ${titleNameOrId(winnerId)}.",
                s"Campeón: ${titleNameOrId(winnerId)}."
              ),
          image = assetFullUrl(lila.ui.CartaoPt.imagemTorneio(s.speed)).some,
          imagemLarga = true
        )

  def round(s: Swiss, r: SwissRoundNumber, team: LightTeam, pairings: Paginator[SwissPairing])(using
      Context
  ) =
    Page(s"${fullName(s, team)} • ${tres("Rodada", "Round", "Ronda")} $r/${s.round}")
      .css("swiss.show"):
        val pager = pagination(p => routes.Swiss.round(s.id, p).url, r.value, s.round.value, showPost = true)
        main(cls := "box swiss__round")(
          boxTop(
            h1(
              a(href := routes.Swiss.show(s.id))(s.name),
              s" • ${tres("Rodada", "Round", "Ronda")} $r/${s.round}"
            )
          ),
          pager(cls := "pagination--top"),
          table(cls := "slist slist-pad")(
            pairings.currentPageResults.map: p =>
              tr(cls := "paginated")(
                td(a(href := routes.Round.watcher(p.gameId, Color.white), cls := "glpt")(s"#${p.gameId}")),
                td(userIdLink(p.white.some)),
                td(p.strResultOf(chess.White)),
                td(p.strResultOf(chess.Black)),
                td(userIdLink(p.black.some))
              )
          ),
          pager(cls := "pagination--bottom")
        )

  private val separator = " • "

  def side(s: Swiss, verdicts: WithVerdicts, streamers: Frag, chat: Option[Frag], topo: Frag = emptyFrag)(
      using ctx: Context
  ) =
    frag(
      topo,
      div(cls := "swiss__meta")(
        st.section(dataIcon := s.perfType.icon.toString)(
          div(
            p(
              s.clock.show,
              separator,
              variantLink(s.variant, s.perfType, shortName = true),
              separator,
              lila.gathering.ui.translateRated(s.settings.rated)
            ),
            p(
              span(cls := "swiss__meta__round")(
                trans.swiss.nbRounds.plural(s.settings.nbRounds, s"${s.round}/${s.settings.nbRounds}")
              ),
              separator,
              a(href := routes.Swiss.home)(trans.swiss.swiss()),
              (Granter.opt(_.ManageTournament) || (ctx.is(s.createdBy) && s.isNotFinished)).option:
                frag(
                  " ",
                  a(
                    href := routes.Swiss.edit(s.id),
                    title := tres("Editar torneio", "Edit tournament", "Editar torneo")
                  )(iconTag(Icon.Gear))
                )
            ),
            ui.showInterval(s)
          )
        ),
        s.settings.description.map: d =>
          st.section(cls := "description")(markdownLinksOrRichText(d)),
        s.settings.payouts.map(gathering.payouts),
        s.looksLikePrize.option(gathering.userPrizeDisclaimer(s.createdBy)),
        s.settings.position
          .flatMap(p => lila.gathering.Thematic.byFen(p.opening))
          .map: pos =>
            div(a(targetBlank, href := pos.url)(pos.name))
          .orElse(s.settings.position.map: fen =>
            div(
              trans.site.customPosition(),
              " • ",
              lila.ui.bits.fenAnalysisLink(fen)
            )),
        teamLink(s.teamId),
        gathering.verdicts(verdicts, s.perfType, s.isEnterable) | br,
        small(trans.site.by(userIdLink(s.createdBy.some))),
        br,
        absClientInstant(s.startsAt)
      ),
      streamers,
      chat
    )
