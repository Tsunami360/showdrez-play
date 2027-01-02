package lila.tournament
package ui

import chess.Rated
import play.api.libs.json.*

import lila.common.Json.given
import lila.common.String.html.markdownLinksOrRichText
import lila.core.config.NetDomain
import lila.core.team.LightTeam
import lila.gathering.Condition.WithVerdicts
import lila.gathering.ui.GatheringUi
import lila.ui.*
import lila.ui.ScalatagsTemplate.{ *, given }

final class TournamentShow(helpers: Helpers, gathering: GatheringUi)(
    variantTeamLinks: Map[chess.variant.Variant.LilaKey, (LightTeam, Frag)]
)(using NetDomain):
  import helpers.{ *, given }

  def apply(
      tour: Tournament,
      verdicts: lila.gathering.Condition.WithVerdicts,
      shieldOwner: Option[UserId],
      data: JsObject,
      chat: Option[(Frag, JsObject)],
      streamers: Frag,
      topo: Frag = emptyFrag // showdrez-play: faixa do organizador
  )(using ctx: Context) =
    val extraCls = tour.scheduleData.so: (freq, speed) =>
      s" tour-sched tour-sched-${freq.name} tour-speed-${speed.name} tour-variant-${tour.variant.key} tour-id-${tour.id}"
    basePage(tour)
      .js(
        PageModule(
          "tournament",
          Json.obj(
            "data" -> data,
            "userId" -> ctx.userId,
            "chat" -> chat._2F,
            "showRatings" -> ctx.pref.showRatings
          )
        )
      ):
        main(cls := s"tour variant-${tour.variant.key}$extraCls")(
          st.aside(cls := "tour__side"):
            side(tour, verdicts, shieldOwner, chat._1F, streamers, topo)
          ,
          div(cls := "tour__main")(div(cls := "box")),
          tour.isCreated.option(div(cls := "tour__faq"):
            faq(tour.rated.some, tour.isPrivate.option(tour.id)))
        )

  def restricted(tour: Tournament)(using ctx: Context) =
    basePage(tour):
      main(cls := s"tour variant-${tour.variant.key}")(
        st.aside(cls := "tour__side"):
          side(tour, WithVerdicts(Nil), none, none, emptyFrag)
        ,
        div(cls := "tour__main")(
          div(cls := "tour__main"):
            div(cls := "box")(
              div(cls := "tour__main__header")(h1(tour.name())),
              tour.winnerId.map: winnerId =>
                p(cls := "box__pad")(
                  trans.arena.tournamentWinners(),
                  ":  ",
                  userIdLink(winnerId.some)
                )
            )
        ),
        tour.isCreated.option(div(cls := "tour__faq"):
          faq(tour.rated.some, tour.isPrivate.option(tour.id)))
      )

  private def basePage(tour: Tournament)(using ctx: Context) =
    Page(s"${tour.name()} #${tour.id}")
      .i18n(_.arena)
      .i18nOpt(tour.isTeamBattle, _.team)
      .css:
        if tour.isTeamBattle then "tournament.show.team-battle"
        else "tournament.show"
      .graph:
        OpenGraph(
          title = s"${tour.name()} • ${tour.clock.show}${tour.variant.exotic.so(s" ${tour.variant.name}")}",
          url = routeUrl(routes.Tournament.show(tour.id)),
          description = tres(
            s"Torneio em arena, ${lila.ui.CartaoPt.dataHora(tour.startsAt)}. ",
            s"Arena tournament, ${lila.ui.CartaoPt.dataHora(tour.startsAt)}. ",
            s"Torneo arena, ${lila.ui.CartaoPt.dataHora(tour.startsAt)}. "
          ) +
            {
              val tipo =
                if tour.rated.yes then tres("valendo pontos", "rated", "por puntos")
                else tres("amistosas", "casual", "amistosas")
              tres(
                s"Partidas de ${tour.clock.show}, $tipo, por ${tour.minutes} minutos. ",
                s"${tour.clock.show} $tipo games for ${tour.minutes} minutes. ",
                s"Partidas de ${tour.clock.show}, $tipo, durante ${tour.minutes} minutos. "
              )
            } +
            tour.winnerId.fold(
              if tour.isFinished then tres("Torneio encerrado.", "Tournament finished.", "Torneo finalizado.")
              else if tour.nbPlayers == 0 then tres("Entre e jogue!", "Join and play!", "¡Únete y juega!")
              else
                s"${lila.ui.CartaoPt.jogadores(tour.nbPlayers)}. ${tres("Entre e jogue!", "Join and play!", "¡Únete y juega!")}"
            ): winnerId =>
              tres(
                s"Campeão: ${titleNameOrId(winnerId)}.",
                s"Winner: ${titleNameOrId(winnerId)}.",
                s"Campeón: ${titleNameOrId(winnerId)}."
              ),
          image = assetFullUrl(
            if tour.isShield then lila.ui.CartaoPt.imagemEscudo(tour.speed)
            else lila.ui.CartaoPt.imagemTorneio(tour.speed)
          ).some,
          imagemLarga = true
        )

  object side:

    private val separator = " • "

    def apply(
        tour: Tournament,
        verdicts: lila.gathering.Condition.WithVerdicts,
        shieldOwner: Option[UserId],
        chat: Option[Frag],
        streamers: Frag,
        topo: Frag = emptyFrag
    )(using ctx: Context) =
      frag(
        topo,
        div(cls := "tour__meta")(
          st.section(cls := "tour__meta__head", dataIcon := tour.perfType.icon.toString)(
            div(
              p(
                tour.clock.show,
                separator,
                variantLink(tour.variant, tour.perfType, shortName = true),
                tour.position.isDefined.so(s"$separator${trans.site.thematic.txt()}"),
                separator,
                tour.durationString
              ),
              lila.gathering.ui.translateRated(tour.rated),
              separator,
              trans.arena.arena(),
              (Granter.opt(_.ManageTournament) || ctx.is(tour.createdBy)).option(
                frag(
                  " ",
                  a(href := routes.Tournament.edit(tour.id), title := trans.arena.editTournament.txt())(
                    iconTag(Icon.Gear)
                  )
                )
              ),
              Granter
                .opt(_.GamesModView)
                .option(
                  frag(
                    " ",
                    a(
                      href := routes.Tournament.moderation(tour.id, "recentlyCreated"),
                      title := tres("Moderação", "Moderation", "Moderación")
                    )(iconTag(Icon.Agent))
                  )
                )
            )
          ),
          tour.teamBattle.map(teamBattle(tour)),
          variantTeamLinks
            .get(tour.variant.key)
            .filter: (team, _) =>
              tour.createdBy.is(UserId.lichess) || tour.singleTeamId.has(team.id)
            .map: (team, link) =>
              st.section(
                if isMyTeamSync(team.id) then frag(trans.team.team(), " ", link)
                else trans.team.joinLichessVariantTeam(link)
              ),
          div(cls := "scrollable-content")(
            shieldOwner.map: owner =>
              st.section(cls := "description")(
                p(cls := "defender", dataIcon := Icon.Shield)(
                  trans.arena.defenderLabel(),
                  " ",
                  userIdLink(owner.some)
                )
              ),
            tour.description.map: d =>
              st.section(cls := "description")(markdownLinksOrRichText(if tour.isShield then
                EscudoTextos.descricao(d)
              else d)),
            tour.payouts.map(gathering.payouts),
            List(
              tour.noBerserk.option(
                div(cls := "text", dataIcon := Icon.Berserk)(trans.arena.noBerserkAllowed())
              ),
              tour.noStreak.option(
                div(cls := "text", dataIcon := Icon.Fire)(trans.arena.noArenaStreaks())
              ),
              tour.isScheduled.not.option(frag(small(trans.site.by(userIdLink(tour.createdBy.some))), br)),
              (!tour.isStarted || (tour.isScheduled && tour.position.isDefined))
                .option(absClientInstant(tour.startsAt))
            ).flatten.nonEmptyOption.map(st.section(_)),
            tour.startingPosition
              .map: pos =>
                st.section(a(href := pos.url)(pos.name))
              .orElse(tour.position.map { fen =>
                st.section(
                  trans.site.customPosition(),
                  separator,
                  lila.ui.bits.fenAnalysisLink(fen.into(chess.format.Fen.Full))
                )
              })
          ),
          gathering.verdicts(verdicts, tour.perfType, tour.isEnterable),
          tour.nonOfficialPrize.option(gathering.userPrizeDisclaimer(tour.createdBy)),
          List(shieldOwner, tour.description, tour.payouts)
            .exists(_.isDefined)
            .option(button(cls := "disclosure"))
        ),
        streamers,
        sideBotsWarning(tour),
        chat
      )

    private def sideBotsWarning(tour: Tournament)(using Translate) =
      tour.conditions.allowsBots.option:
        div(cls := "tour__bots-warning")(
          img(src := staticAssetPath("images/icons/bot.webp")),
          div(
            h2(tres("Torneio com bots", "Bot tournament", "Torneo con bots")),
            p(
              tres(
                "A organização decidiu permitir que contas ",
                "The organizer has decided to let ",
                "La organización decidió permitir que cuentas "
              ),
              userTitleTag(chess.PlayerTitle.BOT),
              tres(" joguem neste torneio.", " accounts play in this tournament.", " jueguen en este torneo.")
            ),
            p(
              tres(
                "Em algumas partidas, você vai enfrentar ",
                "In some of your games you will face ",
                "En algunas partidas te enfrentarás a "
              ),
              strong(tres("programas de xadrez", "chess engines", "programas de ajedrez")),
              "."
            )
          )
        )

    private def teamBattle(tour: Tournament)(battle: TeamBattle)(using ctx: Context) =
      st.section(cls := "team-battle", dataIcon := Icon.Group):
        div(
          p(
            trans.team.battleOfNbTeams.pluralSame(battle.teams.size),
            " ",
            a(href := routes.Cms.lonePage(lila.core.id.CmsPageKey("team-battle-faq"))):
              iconTag(Icon.InfoCircle)
          ),
          trans.team.nbLeadersPerTeam.pluralSame(battle.nbLeaders),
          (ctx.is(tour.createdBy) || Granter.opt(_.ManageTournament)).option(
            frag(
              " ",
              a(href := routes.Tournament.teamBattleEdit(tour.id), title := trans.arena.editTeamBattle.txt()):
                iconTag(Icon.Gear)
            )
          )
        )
  end side

  object faq:

    import trans.arena as tra

    def page(using Context) =
      Page(trans.site.tournamentFAQ.txt()).css("bits.page")(pageContent)

    def pageContent(using Context) =
      main(cls := "page-small box box-pad page")(
        boxTop(
          h1(
            a(href := routes.Tournament.home, dataIcon := Icon.LessThan, cls := "text"),
            trans.site.tournamentFAQ()
          )
        ),
        div(cls := "body")(apply())
      )

    def apply(rated: Option[Rated] = None, privateId: Option[TourId] = None)(using Context) =
      frag(
        privateId.map: id =>
          frag(
            h2(trans.arena.thisIsPrivate()),
            p(trans.arena.shareUrl(routeUrl(routes.Tournament.show(id))))
          ),
        p(trans.arena.willBeNotified()),
        h2(trans.arena.isItRated()),
        p:
          rated.fold(trans.arena.someRated()): r =>
            if r.yes then trans.arena.isRated() else trans.arena.isNotRated()
        ,
        h2(tra.howAreScoresCalculated()),
        p(tra.howAreScoresCalculatedAnswer()),
        h2(tra.berserk()),
        p(tra.berserkAnswer()),
        h2(tra.howIsTheWinnerDecided()),
        p(tra.howIsTheWinnerDecidedAnswer()),
        h2(tra.howArePlayersPaired()),
        p(tra.howDoesPairingWorkAnswer()),
        h2(tra.howDoesItEnd()),
        p(tra.howDoesItEndAnswer()),
        h2(tra.otherRules()),
        p(tra.thereIsACountdown()),
        p(tra.drawingWithinNbMoves.pluralSame(10)),
        p(tra.drawStreakStandard(30)),
        p(tra.drawStreakVariants()),
        table(cls := "slist slist-pad")(
          thead(
            tr(
              th(tra.variant()),
              th(tra.minimumGameLength())
            )
          ),
          tbody(
            tr(
              td(fragList(List(trans.variant.standard(), trans.variant.chess960(), trans.variant.horde()))),
              td(30)
            ),
            tr(
              td(
                fragList(
                  List(trans.variant.antichess(), trans.variant.crazyhouse(), trans.variant.kingOfTheHill())
                )
              ),
              td(20)
            ),
            tr(
              td(
                fragList(
                  List(trans.variant.threeCheck(), trans.variant.atomic(), trans.variant.racingKings())
                )
              ),
              td(10)
            )
          )
        )
      )
  end faq
