package lila.relay
package ui

import chess.tiebreak.Tiebreak
import play.api.data.Form
import play.api.libs.json.Json

import lila.core.net.Continent
import lila.core.study.Visibility
import lila.ui.*
import lila.ui.ScalatagsTemplate.{ *, given }

case class FormNavigation(
    group: Option[RelayGroup.WithTours],
    tour: RelayTour,
    rounds: List[RelayRound],
    roundId: Option[RelayRoundId],
    sourceRound: Option[RelayRound.WithTour] = none,
    targetRound: Option[RelayRound.WithTour] = none,
    newRound: Boolean = false
):
  def tourWithGroup = RelayTour.WithGroupTours(tour, group)
  def tourWithRounds = RelayTour.WithRounds(tour, rounds)
  def round = roundId.flatMap(id => rounds.find(_.id == id))
  def featurableRound = round
    .ifTrue(targetRound.isEmpty)
    .filter: r =>
      r.sync.upstream.forall(_.isUrl)

final class RelayFormUi(helpers: Helpers, ui: RelayUi, pageMenu: RelayMenuUi):
  import helpers.{ *, given }
  import trans.{ broadcast as trb, site as trs }

  private def navigationMenu(nav: FormNavigation)(using ctx: Context) =
    def tourAndRounds(shortName: Option[RelayTour.Name]) = frag(
      a(
        href := routes.RelayTour.edit(nav.tour.id),
        dataIcon := Icon.RadioTower,
        cls := List(
          "text" -> true,
          "relay-form__subnav__tour-parent" -> shortName.isDefined,
          "active" -> (nav.round.isEmpty && !nav.newRound)
        )
      )(
        shortName.fold(frag(nav.tour.name))(strong(_))
      ),
      frag(
        nav.rounds.map: r =>
          a(
            href := routes.RelayRound.edit(r.id),
            cls := List("subnav__subitem text" -> true, "active" -> nav.roundId.has(r.id)),
            dataIcon := (
              if r.isFinished then Icon.Checkmark
              else if r.hasStarted then Icon.DiscBig
              else Icon.DiscOutline
            )
          )(r.name.translate),
        (Granter.opt(_.StudyAdmin) || ctx.userIs(nav.tour.isOwnedBy)).option(
          a(
            href := routes.RelayRound.create(nav.tour.id),
            cls := List(
              "subnav__subitem text" -> true,
              "active" -> nav.newRound,
              "button" -> (nav.rounds.isEmpty && !nav.newRound)
            ),
            dataIcon := Icon.PlusButton
          )(trb.addRound())
        )
      )
    )
    lila.ui.bits.pageMenuSubnav(
      cls := "relay-form__subnav",
      nav.group match
        case None => tourAndRounds(none)
        case Some(g) =>
          frag(
            span(cls := "relay-form__subnav__group")(g.group.name),
            g.withShorterTourNames.tours.toList.map: t =>
              if nav.tour.id == t.id then tourAndRounds(t.name.some)
              else a(href := routes.RelayTour.edit(t.id), cls := List("subnav__item" -> true))(t.name)
          )
    )

  def noAccess(rt: RelayRound | RelayTour)(using Context) =
    val call = rt match
      case r: RelayRound => routes.RelayRound.show("-", "-", r.id)
      case t: RelayTour => t.call
    Page(tres("Sem permissão", "Insufficient permissions", "Sin permiso")).css("bits.relay.form"):
      main(cls := "page page-small")(
        div(cls := "box box-pad")(
          boxTop(h1(tres("Sem permissão", "Insufficient permissions", "Sin permiso"))),
          p(
            tres(
              "Você não pode editar esta transmissão.",
              "You are not allowed to edit this broadcast.",
              "No puedes editar esta transmisión."
            )
          ),
          p(
            a(href := call)(tres("Voltar para a transmissão", "Back to broadcast", "Volver a la transmisión"))
          )
        )
      )

  object round:

    private def page(title: String, nav: FormNavigation)(using Context) =
      Page(title)
        .css("bits.relay.form")
        .js(
          List(
            Esm("bits.flatpickr"),
            Esm("bits.relayForm"),
            esmInit("bits.broadcastForm.i18nCheck")
          ).map(some)
        )
        .i18n(_.broadcast)
        .wrap: body =>
          main(cls := "page page-menu")(
            navigationMenu(nav),
            div(cls := "page-menu__content box box-pad")(body)
          )

    def create(form: Form[RelayRoundForm.Data], nav: FormNavigation)(using Context) =
      val newRoundNav = nav.copy(newRound = true)

      page(trb.newBroadcast.txt(), newRoundNav):
        frag(
          boxTop(
            h1(
              a(href := routes.RelayTour.edit(nav.tour.id))(nav.tour.name),
              " / ",
              trb.addRound()
            )
          ),
          standardFlash,
          inner(form, routes.RelayRound.create(nav.tour.id), newRoundNav)
        )

    def edit(
        r: RelayRound,
        form: Form[RelayRoundForm.Data],
        nav: FormNavigation
    )(using ctx: Context) =
      page(r.name.translate, nav):
        val rt = r.withTour(nav.tour)
        frag(
          boxTop(h1(a(href := rt.path)(rt.fullName))),
          standardFlash,
          nav.targetRound.map: tr =>
            flashMessage("success")(
              tres(
                "A rodada do seu torneio está numa transmissão oficial do Showdrez!",
                "Your tournament round is officially broadcasted by Showdrez!",
                "¡La ronda de tu torneo tiene transmisión oficial de Showdrez!"
              ),
              br,
              strong(a(href := tr.path, cls := "text", dataIcon := Icon.RadioTower)(tr.fullName)),
              "."
            ),
          inner(form, routes.RelayRound.update(r.id), nav),
          div(cls := "relay-form__actions")(
            postForm(action := routes.RelayRound.reset(r.id))(
              submitButton(
                cls := "button button-red button-empty yes-no-confirm",
                title := trb.deleteAllGamesOfThisRound.txt()
              )(strong(trb.resetRound()))
            ),
            (Granter.opt(_.StudyAdmin) || ctx.userIs(nav.tour.isOwnedBy)).option:
              postForm(action := routes.Study.delete(r.studyId))(
                submitButton(
                  cls := "button button-red button-empty yes-no-confirm",
                  title := trb.permanentlyDeleteRound.txt()
                )(strong(trb.deleteRound()))
              )
          )
        )

    private def inner(
        form: Form[RelayRoundForm.Data],
        url: play.api.mvc.Call,
        nav: FormNavigation
    )(using ctx: Context) =
      val contactUsForOfficial = nav.featurableRound.isDefined.option:
        flashMessage("box relay-form__contact-us")(
          p(
            tres(
              "O torneio é seu e você quer que ele apareça na ",
              "Is this your tournament? To have it listed on the ",
              "¿El torneo es tuyo y quieres que aparezca en la "
            ),
            a(href := routes.RelayTour.index(1))(
              tres("página de transmissões", "broadcast page", "página de transmisiones")
            ),
            tres("? Fale com a gente em ", ", contact us at ", "? Escríbenos en "),
            a(href := "/contact")("showdrez.com/contact"),
            "."
          )
        )
      val httpWarning = for
        round <- nav.round
        upstream <- round.sync.upstream
        http <- upstream.hasUnsafeHttp
        https = http.withScheme("https").withPort(-1) // else it adds :80 for some reason
      yield flashMessage("box relay-form__warning")(
        p(
          strong(
            tres(
              "Atenção: uma das fontes usa http://, que não é seguro:",
              "Warning: a source uses an insecure http:// protocol:",
              "Atención: una de las fuentes usa http://, que no es seguro:"
            )
          ),
          br,
          a(href := http.toString)(http.toString)
        ),
        p(
          tres("Você quis dizer ", "Did you mean ", "¿Querías decir "),
          a(href := https.toString)(https.toString),
          "?"
        )
      )
      postForm(cls := "form3 relay-round-form", action := url)(
        (!Granter.opt(_.StudyAdmin)).option:
          div(cls := "form-group")(
            div(cls := "form-group")(ui.howToUse),
            (nav.round.isEmpty && nav.tour.createdAt.isBefore(nowInstant.minusMinutes(1))).option:
              p(dataIcon := Icon.InfoCircle, cls := "text"):
                trb.theNewRoundHelp()
          )
        ,
        form3.globalError(form),
        form3.group(form("name"), trb.roundName(), help = trb.defaultRoundNameHelp().some): field =>
          frag(form3.input(field)(autofocus), nameHelp),
        form3.fieldset(
          tres("De onde vêm as partidas", "Source", "De dónde vienen las partidas"),
          toggle = true.some
        )(cls := "box-pad")(
          form3.group(
            form("syncSource"),
            tres("Tipo de fonte", "Where do the games come from?", "Tipo de fuente")
          )(form3.select(_, RelayRoundForm.sourceTypes.map((k, nome) => k -> nomeDaFonte(k, nome)))),
          div(cls := "relay-form__sync relay-form__sync-url")(
            httpWarning.orElse(contactUsForOfficial),
            form3.group(
              form("syncUrl"),
              trb.sourceSingleUrl(),
              help = trb.sourceUrlHelp().some
            )(form3.input(_)),
            nav.sourceRound.map: source =>
              flashMessage("round-push")(
                tres(
                  "Recebendo em tempo real de ",
                  "Getting real-time updates from ",
                  "Recibiendo en tiempo real de "
                ),
                strong(a(href := source.path)(source.fullName)),
                br,
                tres("Responsável: ", "Owner: ", "Responsable: "),
                fragList(source.tour.ownerIds.toList.map(u => userIdLink(u.some))),
                br,
                tres("Atraso: ", "Delay: ", "Retraso: "),
                source.round.sync.delay.fold("0")(_.toString),
                "s",
                br,
                tres("Início: ", "Start: ", "Inicio: "),
                source.round.startedAt
                  .orElse(source.round.startsAtTime)
                  .fold(frag(tres("sem data", "unscheduled", "sin fecha")))(momentFromNow(_)),
                br,
                tres("Última atualização: ", "Last sync: ", "Última actualización: "),
                source.round.sync.log.events.lastOption.map: event =>
                  frag(
                    momentFromNow(event.at),
                    br,
                    event.error match
                      case Some(err) => s"❌ $err"
                      case _ => s"✅ ${event.moves} ${tres("lances", "moves", "jugadas")}"
                  )
              )
          ),
          form3.group(
            form("syncUrls"),
            tres(
              "Vários links, um por linha",
              "Multiple source URLs, one per line.",
              "Varios enlaces, uno por línea"
            ),
            help = frag(
              tres(
                "As partidas são juntadas na ordem dos links.",
                "The games will be combined in the order of the URLs.",
                "Las partidas se unen en el orden de los enlaces."
              )
            ).some,
            half = false
          )(field =>
            frag(
              httpWarning,
              form3.textarea(field)(rows := 5, spellcheck := "false", cls := "monospace")
            )
          )(cls := "relay-form__sync relay-form__sync-urls none"),
          form3.group(
            form("syncIds"),
            trb.sourceGameIds(),
            half = false
          )(form3.input(_))(cls := "relay-form__sync relay-form__sync-ids none"),
          form3.group(
            form("syncUsers"),
            tres(
              "Até 100 nomes de usuário do Showdrez, separados por espaço",
              "Up to 100 Showdrez usernames, separated by spaces",
              "Hasta 100 nombres de usuario de Showdrez, separados por espacios"
            ),
            half = false
          )(form3.input(_))(cls := "relay-form__sync relay-form__sync-users none"),
          div(cls := "form-group relay-form__sync relay-form__sync-push none")(
            contactUsForOfficial,
            p(
              tres(
                "O seu aplicativo envia o PGN das partidas para este endereço, com uma chave que tenha a permissão study:write:",
                "Your app sends the PGN of the games to this address, with a token that has the study:write permission:",
                "Tu aplicación envía el PGN de las partidas a esta dirección, con una clave que tenga el permiso study:write:"
              )
            ),
            nav.round match
              case Some(r) => pre(s"POST ${routeUrl(routes.RelayRound.push(r.id))}")
              case None =>
                p(
                  em(
                    tres(
                      "(aparece aqui depois de salvar a rodada)",
                      "(shown here once the round is saved)",
                      "(aparece aquí al guardar la ronda)"
                    )
                  )
                )
            ,
            p(
              a(
                href := s"${routes.OAuthToken.create}?scopes[]=study:write&description=showdrez-play",
                targetBlank
              )(
                tres("Criar a chave", "Create the token", "Crear la clave")
              ),
              " • ",
              a(href := routes.RelayTour.help, targetBlank)(
                tres("Ver como funciona", "See how it works", "Ver cómo funciona")
              )
            ),
            p(
              tres(
                "Para enviar um arquivo PGN à mão, salve a rodada, abra a página dela, toque na aba “1 Jogo” e em “Adicionar um novo capítulo”, aba PGN.",
                "To upload a PGN file by hand, save the round, open its page, go to the “1 Game” tab and use “Add a new chapter”, PGN tab.",
                "Para subir un archivo PGN a mano, guarda la ronda, abre su página, ve a la pestaña “1 Partida” y usa “Añadir nuevo capítulo”, pestaña PGN."
              )
            )
          ),
          form3.split(cls := "relay-form__sync relay-form__sync-url relay-form__sync-urls none")(
            form3.group(
              form("onlyRound"),
              raw(
                tres(
                  "Filtrar pelo número da rodada",
                  "Filter games by round number",
                  "Filtrar por número de ronda"
                )
              ),
              help = frag(
                tres(
                  "Opcional. Fica só com as partidas da fonte que são desta rodada.",
                  "Optional, only keep games from the source that match a round number.",
                  "Opcional. Solo deja las partidas de la fuente que son de esta ronda."
                ),
                br,
                tres("Usa a etiqueta ", "It uses the PGN ", "Usa la etiqueta "),
                strong("Round"),
                tres(
                  " do PGN. Estas valem para a rodada 3:",
                  " tag. These would match round 3:",
                  " del PGN. Estas valen para la ronda 3:"
                ),
                pre(
                  """[Round "3"]
[Round "3.1"]"""
                ),
                tres(
                  "Com o número da rodada preenchido, partidas sem a etiqueta ",
                  "If you set a round number, then games without a ",
                  "Con el número de ronda puesto, las partidas sin la etiqueta "
                ),
                strong("Round"),
                tres(" ficam de fora.", " tag are dropped.", " quedan fuera.")
              ).some,
              half = true
            )(form3.input(_)),
            form3.group(
              form("slices"),
              raw(tres("Escolher as mesas", "Select slices of the games", "Elegir los tableros")),
              help = frag(
                tres(
                  "Opcional. Escolhe as partidas pela posição na fonte.",
                  "Optional. Select games based on their position in the source.",
                  "Opcional. Elige las partidas por su posición en la fuente."
                ),
                br,
                pre(
                  tres(
                    """
1           só a primeira mesa
1-4         as 4 primeiras mesas
1,2,3,4     o mesmo: as 4 primeiras mesas
11-15,21-25 mesas 11 a 15 e 21 a 25
2,3,7-9     mesas 2, 3, 7, 8 e 9
""",
                    """
1           only select the first board
1-4         only select the first 4 boards
1,2,3,4     same as above, first 4 boards
11-15,21-25 boards 11 to 15, and boards 21 to 25
2,3,7-9     boards 2, 3, 7, 8, and 9
""",
                    """
1           solo el primer tablero
1-4         los 4 primeros tableros
1,2,3,4     lo mismo: los 4 primeros tableros
11-15,21-25 tableros 11 a 15 y 21 a 25
2,3,7-9     tableros 2, 3, 7, 8 y 9
"""
                  )
                ),
                tres(
                  "A escolha é feita depois do filtro da rodada.",
                  "Slicing is done after filtering by round number.",
                  "La elección se hace después del filtro de ronda."
                )
              ).some,
              half = true
            )(form3.input(_))
          )
        ),
        form3.fieldset(tres("Quando começa", "When does it start", "Cuándo empieza"), toggle = true.some)(
          cls := "box-pad"
        )(
          form3.split(
            form3.group(
              form("startsAt"),
              trb.startDateTimeZone(strong(nav.tour.info.timeZoneOrDefault.getId)),
              help = trb.startDateHelp().some,
              half = true
            )(form3.flatpickr(_, local = true, minDate = None)),
            form3.checkboxGroup(
              form("startsAfterPrevious"),
              tres(
                "Quando a rodada anterior terminar",
                "When the previous round completes",
                "Cuando termine la ronda anterior"
              ),
              half = true,
              help = frag(
                tres(
                  "Sem data marcada: a rodada começa sozinha quando a anterior terminar.",
                  "The start date is unknown, and the round will start automatically when the previous round completes.",
                  "Sin fecha: la ronda empieza sola cuando termina la anterior."
                )
              ).some
            )
          )
        ),
        form3.fieldset(
          tres("Avançado", "Advanced", "Avanzado"),
          toggle = nav.round.exists(_.sync.delay.isDefined).some
        )(
          form3.split(
            form3.group(
              form("delay"),
              raw(tres("Atraso em segundos", "Delay in seconds", "Retraso en segundos")),
              help = frag(
                tres(
                  "Opcional. Quanto tempo segurar os lances antes de mostrar.",
                  "Optional, how long to delay moves coming from the source.",
                  "Opcional. Cuánto tiempo retener las jugadas antes de mostrarlas."
                ),
                br,
                tres(
                  "Some o atraso ao horário de início. Ex.: torneio às 20:00 com 15 minutos de atraso, marque 20:15.",
                  "Add this delay to the start date of the event. E.g. if a tournament starts at 20:00 with a delay of 15 minutes, set the start date to 20:15.",
                  "Suma el retraso a la hora de inicio. Ej.: torneo a las 20:00 con 15 minutos de retraso, pon 20:15."
                )
              ).some,
              half = true
            )(form3.input(_, typ = "number")),
            form3.group(
              form("status"),
              tres("Situação atual", "Current status", "Estado actual"),
              help = frag(
                tres(
                  "O Showdrez costuma descobrir a situação sozinho, mas você pode mudar aqui se precisar.",
                  "Showdrez can usually detect the round status, but you can also set it manually if needed.",
                  "Showdrez suele detectar el estado solo, pero puedes cambiarlo aquí si hace falta."
                )
              ).some,
              half = true
            ):
              form3.select(
                _,
                Seq(
                  "new" -> tres("Não começou", "New", "No ha empezado"),
                  "started" -> tres("Em andamento", "Started", "En curso"),
                  "finished" -> tres("Terminada", "Finished", "Terminada")
                )
              )
          )
        ),
        form3
          .fieldset(
            tres("Ordem das partidas", "Game ordering", "Orden de las partidas"),
            toggle = nav.round.flatMap(_.sync.reorder).isDefined.some
          )(
            cls := "box-pad"
          )(
            form3.group(
              form("reorder"),
              tres(
                "Opcional: ordenar as partidas pelos nomes",
                "Optional: reorder games by player names",
                "Opcional: ordenar las partidas por los nombres"
              ),
              help = frag( // do not translate
                tres(
                  "Uma linha por partida, com o nome de um ou dos dois jogadores.",
                  "One line per game, containing one or two player names.",
                  "Una línea por partida, con el nombre de uno o de los dos jugadores."
                ),
                br,
                tres("Exemplo:", "Example:", "Ejemplo:"),
                pre("""Helmut Kleissl
Hanna Marie ; Kozul, Zdenko"""),
                tres(
                  "Sem isto, vale a ordem da fonte. As partidas que não estiverem na lista ficam depois.",
                  "By default the source game order is used. Extra games are added after the reordered ones.",
                  "Sin esto, vale el orden de la fuente. Las partidas que no estén en la lista van después."
                )
              ).some,
              half = true
            )(form3.textarea(_)(rows := 7, spellcheck := "false", cls := "monospace"))
          ),
        (nav.tour.showScores || nav.tour.showRatingDiffs).option(
          form3.fieldset(
            tres("Pontuação diferente", "Custom scoring", "Puntuación distinta"),
            toggle = nav.round.exists(r => r.customScoring.isDefined || r.teamCustomScoring.isDefined).some
          )(
            nav.tour.showRatingDiffs.option(
              form3.split(
                form3.group(form("rated"), raw(""), half = true): field =>
                  val withDefault =
                    if nav.newRound && field.value.isEmpty then field.copy(value = "true".some) else field
                  form3.checkboxGroup(
                    withDefault,
                    tres("Rodada vale rating", "Rated round", "Ronda válida para rating"),
                    help = frag(
                      tres(
                        "Conta esta rodada no cálculo da variação de rating",
                        "Include this round when calculating players' rating changes",
                        "Cuenta esta ronda en el cálculo de la variación de rating"
                      )
                    ).some,
                    half = true
                  )
                ,
                form3.group(
                  form("fideTCOverride"),
                  trb.fideRatingCategory(),
                  help = frag(
                    tres(
                      "Opcional. Usa outra categoria de rating FIDE nesta rodada",
                      "Optional. Override the FIDE rating category for this round",
                      "Opcional. Usa otra categoría de rating FIDE en esta ronda"
                    )
                  ).some,
                  half = true
                ):
                  form3.select(
                    _,
                    chess.FideTC.values.map: tc =>
                      tc.toString -> tc.toString.capitalize,
                    default = "".some
                  )
              )
            ),
            Color.all.map: color =>
              form3.split:
                List("win", "draw").map: result =>
                  form3.group(
                    form("customScoring")(color.name)(result),
                    pontosPor(result, color),
                    half = true
                  )(
                    form3.input(_)(tpe := "number", step := 0.01f, min := 0.0f, max := 10.0f)
                  )
            ,
            p(
              tres(
                "Opcional. Muda a pontuação automática. De 0 a 10 pontos, com até 2 casas decimais. O padrão é 1 por vitória e 0,5 por empate.",
                "Optional. Affects automatic scoring. Points must be >= 0 and <=10. At most 2 decimal places. Default = 1.0 for a win and 0.5 for a draw.",
                "Opcional. Cambia la puntuación automática. De 0 a 10 puntos, con hasta 2 decimales. Lo normal es 1 por victoria y 0,5 por empate."
              )
            ),
            br,
            nav.tour.teamTable.option:
              form3.split:
                List("win", "draw").map: result =>
                  form3.group(
                    form("teamCustomScoring")(result),
                    if result == "win" then
                      tres(
                        "Pontos da equipe por vitória no match",
                        "Team points for a match win",
                        "Puntos del equipo por ganar el match"
                      )
                    else
                      tres(
                        "Pontos da equipe por empate no match",
                        "Team points for a match draw",
                        "Puntos del equipo por empatar el match"
                      )
                    ,
                    half = true
                  )(
                    form3.input(_)(tpe := "number", step := 0.01f, min := 0.0f, max := 10.0f)
                  )
          )
        ),
        Granter
          .opt(_.StudyAdmin)
          .option(
            form3.fieldset(
              tres("Só para a equipe", "Broadcast admin", "Solo para el equipo"),
              toggle = false.some
            )(
              form3.split(
                form3.group(
                  form("caption"),
                  tres(
                    "Nome da rodada no destaque da página inicial",
                    "Homepage spotlight custom round name",
                    "Nombre de la ronda en el destacado de la página de inicio"
                  ),
                  help = raw(
                    tres(
                      "Vazio: usa o nome da rodada",
                      "Leave empty to use the round name",
                      "Vacío: usa el nombre de la ronda"
                    )
                  ).some,
                  half = true
                ):
                  form3.input(_)
                ,
                form3.group(
                  form("period"),
                  tres("Intervalo em segundos", "Period in seconds", "Intervalo en segundos"),
                  help = frag(
                    tres(
                      "Opcional. Tempo entre as consultas à fonte, de 2 a 60 s. Vazio: automático.",
                      "Optional, how long to wait between requests. Min 2s, max 60s. Defaults to automatic based on the number of viewers.",
                      "Opcional. Tiempo entre consultas a la fuente, de 2 a 60 s. Vacío: automático."
                    )
                  ).some,
                  half = true
                )(form3.input(_, typ = "number"))
              ),
              nav.newRound.not.option:
                form3.split(
                  form3.group(
                    form("move"),
                    tres(
                      "Mudar a rodada de lugar",
                      "Reorder the round in the tournament",
                      "Cambiar la ronda de lugar"
                    ),
                    half = true
                  )(
                    form3.select(
                      _,
                      List(
                        "true" -> tres("Para cima", "Move up", "Hacia arriba"),
                        "false" -> tres("Para baixo", "Move down", "Hacia abajo")
                      ),
                      default = tres("Não mudar", "Don't move", "No cambiar").some
                    )
                  )
                )
            )
          ),
        form3.actions(
          a(href := nav.tour.call)(trs.cancel()),
          form3.submit(trs.apply())
        )
      )

  object tour:

    private def page(title: String, menu: Either[String, FormNavigation])(using Context) =
      Page(title)
        .css("bits.relay.form", "bits.tagify")
        .js(
          List(
            Esm("bits.relayForm"),
            esmInit("bits.broadcastForm.i18nCheck"),
            esmInitObj(
              "bits.broadcastGroup",
              Json.obj("studyAdmin" -> Granter.opt(_.StudyAdmin), "broadcaster" -> Granter.opt(_.Relay))
            )
          )
            .map(some)
        )
        .i18n(_.broadcast)
        .wrap: body =>
          main(cls := "page page-menu")(
            menu.fold(pageMenu(_), navigationMenu),
            div(cls := "page-menu__content box box-pad")(body)
          )

    def create(form: Form[lila.relay.RelayTourForm.Data])(using Context, Me) =
      page(trb.newBroadcast.txt(), menu = Left("new")).markdownTextarea:
        frag(
          boxTop(h1(dataIcon := Icon.RadioTower, cls := "text")(trb.newBroadcast())),
          postForm(cls := "form3", action := routes.RelayTour.create)(
            inner(form, none),
            form3.actions(
              a(href := routes.RelayTour.index(1))(trs.cancel()),
              form3.submit(trs.apply())
            )
          )
        )

    def edit(form: Form[RelayTourForm.Data], nav: FormNavigation)(using ctx: Context, me: Me) =
      page(nav.tour.name.value, menu = Right(nav)).markdownTextarea:
        frag(
          boxTop(h1(a(href := nav.tour.call)(nav.tour.name))),
          standardFlash,
          image(nav.tour),
          postForm(cls := "form3", action := routes.RelayTour.update(nav.tour.id))(
            inner(form, nav.tourWithGroup.some),
            form3.actions(
              a(href := nav.tour.call)(trs.cancel()),
              form3.submit(trs.apply())
            )
          ),
          div(cls := "relay-form__actions")(
            (!nav.tour.official && (Granter.opt(_.StudyAdmin) || nav.tour.isOwnedBy(me))).option:
              postForm(action := routes.RelayTour.delete(nav.tour.id))(
                submitButton(
                  cls := "button button-red button-empty yes-no-confirm",
                  title := trb.permanentlyDeleteTournament.txt()
                )(strong(trb.deleteTournament()))
              )
            ,
            Granter
              .opt(_.Relay)
              .option(
                postForm(action := routes.RelayTour.cloneTour(nav.tour.id))(
                  submitButton(
                    cls := "button button-green button-empty yes-no-confirm",
                    title := tres(
                      "Duplicar esta transmissão e as rodadas dela?",
                      "Clone this broadcast, its rounds, and their studies?",
                      "¿Duplicar esta transmisión y sus rondas?"
                    )
                  )(
                    strong(
                      tres("Duplicar a transmissão", "Clone as broadcast admin", "Duplicar la transmisión")
                    )
                  )
                )
              )
          )
        )

    private val sortedTiebreaks = Tiebreak.preset.sortBy(_.extendedCode)

    private def inner(form: Form[RelayTourForm.Data], tg: Option[RelayTour.WithGroupTours])(using
        Context,
        Me
    ) =
      frag(
        (!Granter.opt(_.StudyAdmin)).option(div(cls := "form-group")(ui.howToUse)),
        form3.globalError(form),
        form3.split(
          form3.group(form("name"), trb.tournamentName(), half = true): field =>
            frag(form3.input(field)(autofocus), nameHelp),
          form3.group(
            form("visibility"),
            trans.study.visibility(),
            half = true
          )(
            form3.select(
              _,
              List(
                Visibility.public.key -> tres("Pública", "Public", "Pública"),
                Visibility.unlisted.key -> tres(
                  "Não listada (só com o link)",
                  "Unlisted (from URL only)",
                  "No listada (solo con el enlace)"
                ),
                Visibility.`private`.key -> tres(
                  "Privada (só convidados)",
                  "Private (invited members only)",
                  "Privada (solo invitados)"
                )
              ),
              disabled = tg.flatMap(_.tour.tier).isDefined && !Granter(_.Relay)
            )
          )
        ),
        form3.fieldset(trb.optionalDetails(), toggle = tg.exists(_.tour.info.nonEmpty).some)(
          form3.split(
            form3.group(
              form("info.format"),
              trb.tournamentFormat(),
              help = frag(
                tres(
                  """Ex.: "suíço, 5 rodadas" ou "todos contra todos, 8 jogadores"""",
                  """e.g. "8-player round-robin" or "5-round Swiss"""",
                  """Ej.: "suizo, 5 rondas" o "todos contra todos, 8 jugadores""""
                )
              ).some,
              half = true
            )(form3.input(_)),
            form3.group(
              form("info.location"),
              trb.tournamentLocation(),
              help = frag(
                tres(
                  """Ex.: "Fortaleza, Brasil" ou "showdrez.com"""",
                  """e.g. "Paris, France" or "showdrez.com"""",
                  """Ej.: "Madrid, España" o "showdrez.com""""
                )
              ).some,
              half = true
            )(form3.input(_))
          ),
          form3.split(
            form3.group(
              form("info.players"),
              trb.topPlayers(),
              help = frag(
                tres(
                  "Até 4 jogadores, separados por vírgula",
                  "Up to 4 players, separated by commas",
                  "Hasta 4 jugadores, separados por comas"
                )
              ).some,
              half = true
            )(form3.input(_)),
            form3.group(
              form("info.timeZone"),
              trb.timezone(),
              help = frag(
                tres(
                  "Vale para os horários das rodadas",
                  "Used to set round dates using their local time",
                  "Vale para los horarios de las rondas"
                )
              ).some,
              half = true
            ):
              form3.select(_, timeZone.translatedChoices)
          ),
          form3.split(
            form3.group(
              form("info.tc"),
              trs.timeControl(),
              help = frag(
                tres(
                  """Ex.: "15 min + 10 s por lance"""",
                  """e.g. "15 min + 10 sec / move"""",
                  """Ej.: "15 min + 10 s por jugada""""
                )
              ).some,
              half = true
            )(form3.input(_)),
            form3.group(
              form("info.fideTC"),
              trb.fideRatingCategory(),
              help = frag(
                tres("Qual rating FIDE mostrar", "Which FIDE ratings to use", "Qué rating FIDE mostrar")
              ).some,
              half = true
            ):
              form3.select(
                _,
                chess.FideTC.values.map: tc =>
                  tc.toString -> tc.toString.capitalize
              )
          ),
          form3.split(
            form3.group(
              form("info.website"),
              trb.officialWebsite(),
              help = frag(
                tres("Endereço do site do torneio", "External website URL", "Dirección del sitio del torneo")
              ).some,
              half = true
            )(form3.input(_)),
            form3.group(
              form("info.standings"),
              trb.officialStandings(),
              help = frag(
                tres(
                  "Endereço da classificação, ex.: chess-results.com",
                  "External website URL, e.g. chess-results.com, info64.org",
                  "Dirección de la clasificación, ej.: chess-results.com"
                )
              ).some,
              half = true
            )(form3.input(_))
          ),
          form3.split(
            form3.group(
              form("info.regulations"),
              trb.regulations(),
              help = frag(
                tres("Endereço do regulamento", "External regulations URL", "Dirección del reglamento")
              ).some,
              half = true
            )(form3.input(_))
          ),
          form3.group(
            form("markdown"),
            trb.fullDescription(),
            help = trb
              .fullDescriptionHelp(
                a(
                  href := "https://guides.github.com/features/mastering-markdown/",
                  targetBlank
                )("Markdown"),
                20000.localize
              )
              .some
          ): field =>
            lila.ui.bits.markdownEditor(MarkdownRealm.broadcast):
              form3.textarea(field)(rows := 10)
        ),
        form3
          .fieldset(
            tres("Recursos", "Features", "Funciones"),
            toggle = tg
              .map(_.tour)
              .exists: t =>
                !t.showScores || !t.showRatingDiffs || t.teamTable || t.showTeamScores
              .some
          )(
            form3.split(
              form3.checkboxGroup(
                form("showScores"),
                trb.showScores(),
                half = true
              ),
              form3.checkboxGroup(
                form("showRatingDiffs"),
                tres(
                  "Mostrar a variação de rating dos jogadores",
                  "Show player's rating diffs",
                  "Mostrar la variación de rating de los jugadores"
                ),
                half = true
              )
            ),
            form3.split(
              form3.checkboxGroup(
                form("teamTable"),
                trans.team.teamTournament(),
                help = frag(
                  tres(
                    "Mostra a tabela de equipes. O PGN precisa das etiquetas WhiteTeam e BlackTeam.",
                    "Show a team table. Requires WhiteTeam and BlackTeam PGN tags.",
                    "Muestra la tabla de equipos. El PGN necesita las etiquetas WhiteTeam y BlackTeam."
                  )
                ).some,
                half = true
              ),
              form3.checkboxGroup(
                form("showTeamScores"),
                tres(
                  "Mostrar a pontuação das equipes",
                  "Show team scores based on game results",
                  "Mostrar la puntuación de los equipos"
                ),
                help = frag(
                  tres(
                    "Calcula os pontos de match (MP) e de partida (GP) das equipes.",
                    "Compute and show match points (MP) and game points (GP) for teams.",
                    "Calcula los puntos de match (MP) y de partida (GP) de los equipos."
                  )
                ).some,
                half = true
              )
            )
          ),
        form3.fieldset(
          tres("Jogadores e equipes", "Players & Teams", "Jugadores y equipos"),
          toggle = List("players", "teams").exists(k => form(k).value.exists(_.nonEmpty)).some
        )(
          form3.split(
            form3.group(
              form("players"),
              trb.replacePlayerTags(),
              help = frag( // do not translate
                tres(
                  "Uma linha por jogador, assim:",
                  "One line per player, formatted as such:",
                  "Una línea por jugador, así:"
                ),
                pre(
                  tres(
                    "nome do jogador / código FIDE",
                    "player name / FIDE ID",
                    "nombre del jugador / código FIDE"
                  )
                ),
                tres("Exemplo:", "Example:", "Ejemplo:"),
                pre("""Magnus Carlsen / 1503014"""),
                tres(
                  "Maiúsculas e pontuação não importam, e valem todas as combinações de 2 palavras do nome:",
                  "Player names ignore case and punctuation, and match all possible combinations of 2 words:",
                  "Las mayúsculas y la puntuación no importan, y valen todas las combinaciones de 2 palabras del nombre:"
                ),
                br,
                tres(
                  """"Jorge Rick Vito" vale para "Jorge Rick", "jorge vito", "Rick, Vito" etc.""",
                  """"Jorge Rick Vito" will match "Jorge Rick", "jorge vito", "Rick, Vito", etc.""",
                  """"Jorge Rick Vito" sirve para "Jorge Rick", "jorge vito", "Rick, Vito", etc."""
                ),
                br,
                tres(
                  "Se o título é MN (NM), use a sigla internacional:",
                  "If the player is NM or WNM, you can:",
                  "Si el título es NM o WNM, puedes:"
                ),
                pre(
                  tres(
                    "nome do jogador / código FIDE / NM",
                    "player name / FIDE ID / title",
                    "nombre del jugador / código FIDE / NM"
                  )
                ),
                tres(
                  "Você também pode definir tudo à mão:",
                  "Alternatively, you may set tags manually, like so:",
                  "También puedes definir todo a mano:"
                ),
                pre(
                  tres(
                    "nome / FIDE / título / rating / nome novo / país",
                    "player name / FIDE ID / title / rating / new name / new fed",
                    "nombre / FIDE / título / rating / nombre nuevo / país"
                  )
                ),
                tres(
                  "Nada é obrigatório. Exemplo:",
                  "All values are optional. Example:",
                  "Nada es obligatorio. Ejemplo:"
                ),
                pre("""Magnus Carlsen / / GM / 2863
YouGotLittUp / / / 1890 / Louis Litt / FID""")
              ).some,
              half = true
            )(form3.textarea(_)(rows := 3, spellcheck := "false", cls := "monospace")),
            form3.group(
              form("teams"),
              tres(
                "Opcional: jogadores de cada equipe",
                "Optional: assign players to teams",
                "Opcional: jugadores de cada equipo"
              ),
              help = frag( // do not translate
                tres(
                  "Uma linha por jogador, assim:",
                  "One line per player, formatted as such:",
                  "Una línea por jugador, así:"
                ),
                pre(
                  tres(
                    "Nome da equipe; código FIDE ou nome do jogador",
                    "Team name; Fide Id or Player name",
                    "Nombre del equipo; código FIDE o nombre del jugador"
                  )
                ),
                tres("Exemplo:", "Example:", "Ejemplo:"),
                pre("""Team Cats ; 3408230
Team Dogs ; Scooby Doo"""),
                tres(
                  "Sem isto, valem as etiquetas WhiteTeam e BlackTeam do PGN.",
                  "By default the PGN tags WhiteTeam and BlackTeam are used.",
                  "Sin esto, valen las etiquetas WhiteTeam y BlackTeam del PGN."
                )
              ).some,
              half = true
            )(form3.textarea(_)(rows := 3, spellcheck := "false", cls := "monospace"))
          )
        ),
        form3.fieldset(
          tres("Desempates", "Tiebreaks", "Desempates"),
          toggle = tg.map(_.tour).exists(_.tiebreaks.isDefined).some
        ):
          form3.split(
            (0 until 5).map: i =>
              form3.group(
                form(s"tiebreaks[$i]"),
                s"${tres("Desempate", "Tiebreak", "Desempate")} ${i + 1}",
                half = true
              ):
                form3.select(
                  _,
                  sortedTiebreaks.map: t =>
                    t.extendedCode -> s"${t.description} (${t.extendedCode})",
                  default = tres(
                    "Opcional. Escolha um desempate",
                    "Optional. Select a tiebreak",
                    "Opcional. Elige un desempate"
                  ).some
                )
            ,
            p(dataIcon := Icon.InfoCircle, cls := "text")(
              tres(
                "Os desempates funcionam melhor em torneios todos contra todos, com todas as partidas jogadas e transmitidas. ",
                "Tiebreaks are best suited for round-robin tournaments where all games are broadcasted and played. ",
                "Los desempates funcionan mejor en torneos todos contra todos, con todas las partidas jugadas y transmitidas. "
              ),
              tres(
                "O resultado pode ser diferente do oficial se o critério usar folgas e ausências.",
                "Tiebreaks will differ from official results if the tiebreak method utilises byes and forfeits.",
                "El resultado puede diferir del oficial si el criterio usa descansos e incomparecencias."
              )
            )
          )
        ,
        tg.map: t =>
          form3.fieldset(
            tres("Agrupar transmissões", "Grouping", "Agrupar transmisiones"),
            toggle = form.errors.exists(_.key.contains("grouping")).some
          ):
            grouping(form, t)
        ,
        if Granter.opt(_.Relay) then
          frag(
            form3.fieldset(
              tres("Só para a equipe", "Broadcast admin", "Solo para el equipo"),
              toggle = true.some
            )(
              form3.split(
                form3.group(
                  form("tier"),
                  raw(
                    tres(
                      "Transmissão oficial do Showdrez",
                      "Official Showdrez broadcast tier",
                      "Transmisión oficial de Showdrez"
                    )
                  ),
                  help = raw(
                    tres(
                      "Oficial aparece na página de transmissões; o nível define a ordem",
                      "Priority and ranking - for admins only",
                      "La oficial aparece en la página de transmisiones; el nivel define el orden"
                    )
                  ).some,
                  half = true
                )(
                  form3.select(
                    _,
                    List(
                      "" -> tres(
                        "Não oficial (da comunidade)",
                        "Non official",
                        "No oficial (de la comunidad)"
                      ),
                      "3" -> tres(
                        "Oficial: destaque normal",
                        "Official: normal tier",
                        "Oficial: nivel normal"
                      ),
                      "4" -> tres("Oficial: destaque alto", "Official: high tier", "Oficial: nivel alto"),
                      "5" -> tres("Oficial: destaque máximo", "Official: best tier", "Oficial: nivel máximo")
                    )
                  )
                ),
                Granter
                  .opt(_.StudyAdmin)
                  .option(
                    form3.checkboxGroup(
                      form("spotlight.enabled"),
                      tres(
                        "Destacar na página inicial",
                        "Show a homepage spotlight",
                        "Destacar en la página de inicio"
                      ),
                      help = raw(
                        tres(
                          "Aparece na página inicial de 1 hora antes até o fim da rodada (30 minutos antes, se o nível não for o máximo)",
                          "As a Big Blue Button - for admins only",
                          "Aparece en la página de inicio desde 1 hora antes hasta el final de la ronda (30 minutos si el nivel no es el máximo)"
                        )
                      ).some,
                      half = true
                    )
                  )
              ),
              Granter
                .opt(_.StudyAdmin)
                .option(
                  frag(
                    form3.split(
                      form3.group(
                        form("spotlight.title"),
                        tres(
                          "Nome do torneio no destaque",
                          "Homepage spotlight custom tournament name",
                          "Nombre del torneo en el destacado"
                        ),
                        help = raw(
                          tres(
                            "Vazio: usa o nome do torneio",
                            "Leave empty to use the tournament name",
                            "Vacío: usa el nombre del torneo"
                          )
                        ).some,
                        half = true
                      )(form3.input(_)),
                      form3.group(
                        form("spotlight.lang"),
                        tres("Idioma do destaque", "Homepage spotlight language", "Idioma del destacado"),
                        help = raw(
                          tres(
                            "Português e inglês aparecem para todos. Outro idioma: só para quem o usa.",
                            "Portuguese and English are shown to everyone. Any other language only to those who use it.",
                            "Portugués e inglés aparecen para todos. Otro idioma: solo para quien lo usa."
                          )
                        ).some,
                        half = true
                      ):
                        form3.select(
                          _,
                          // showdrez-play: português primeiro, e é o que vem marcado
                          langList.popularLanguagesForm.choices
                            .sortBy(_._1 != RelayTour.Spotlight.idiomaPadrao)
                        )
                    ),
                    form3.split(
                      form3.group(
                        form("spotlight.continent"),
                        tres(
                          "Continente do destaque",
                          "Homepage spotlight continent",
                          "Continente del destacado"
                        ),
                        help = raw(
                          tres(
                            "Só aparece para quem acessa deste continente.",
                            "Only show to users connecting from this continent, based on their IP address.",
                            "Solo aparece para quien accede desde este continente."
                          )
                        ).some,
                        half = true
                      ):
                        form3.select(
                          _,
                          Continent.values.map(c => c.code -> c.name),
                          default = tres("Todos", "Everywhere", "Todos").some
                        )
                      ,
                      form3.checkboxGroup(
                        form("orphanWarn"),
                        tres(
                          "Avisar sobre mesas paradas",
                          "Warn about Orphan Boards",
                          "Avisar sobre tableros parados"
                        ),
                        help = raw(
                          tres(
                            "Avisa a equipe quando uma mesa para de receber lances da fonte. Desligue se houver partidas postas à mão.",
                            "Send a warning to the Broadcast team when boards are not receiving updates from the source. Disable if there are manually entered boards.",
                            "Avisa al equipo cuando un tablero deja de recibir jugadas de la fuente. Desactívalo si hay partidas puestas a mano."
                          )
                        ).some,
                        half = true
                      )
                    )
                  )
                )
            )
          )
        else form3.hidden(form("tier")),
        (tg.isDefined && Granter.opt(_.RelayStream)).option(
          frag(
            form3.fieldset(
              tres("Vídeo da transmissão", "Pinned stream", "Video de la transmisión"),
              toggle = form("pinnedStream.url").value.isDefined.some
            )(
              form3.split(
                form3.group(
                  form("pinnedStream.url"),
                  tres("Link do vídeo", "Stream URL", "Enlace del video"),
                  help = frag(
                    p(
                      tres(
                        "Mostra um vídeo ao vivo na transmissão. Exemplos:",
                        "Embed a live stream in the broadcast. Examples:",
                        "Muestra un video en vivo en la transmisión. Ejemplos:"
                      )
                    ),
                    streamUrlExamples
                  ).some,
                  half = true
                )(form3.input(_)),
                form3.group(
                  form("pinnedStream.name"),
                  tres("Nome do vídeo", "Stream name", "Nombre del video"),
                  half = true
                )(form3.input(_))
              ),
              form3.split(
                form3.group(
                  form("pinnedStream.text"),
                  tres("Texto do link do vídeo", "Stream link label", "Texto del enlace del video"),
                  help = frag(
                    tres(
                      "Opcional. Mostra um texto sobre a imagem que leva ao vídeo.",
                      "Optional. Show a label on the image link to your live stream.",
                      "Opcional. Muestra un texto sobre la imagen que lleva al video."
                    ),
                    br,
                    tres(
                      "Exemplo: “Assista ao vivo no YouTube!”",
                      "Example: 'Watch us live on YouTube!'",
                      "Ejemplo: “¡Míranos en vivo en YouTube!”"
                    )
                  ).some
                )(form3.input(_))
              )
            ),
            form3.fieldset(
              tres("Outros vídeos", "Extra streams", "Otros videos"),
              toggle = form("extraStreams[0].url").value.isDefined.some
            )(
              p(cls := "form-help")(
                tres(
                  "Outros vídeos do YouTube ou da Twitch. Exemplos:",
                  "Additional YouTube or Twitch streams, listed in the streamers menu next to Showdrez streamers. Example URLs:",
                  "Otros videos de YouTube o Twitch. Ejemplos:"
                )
              ),
              streamUrlExamples(cls := "form-help"),
              br,
              (0 until RelayTourForm.maxExtraStreams).map: i =>
                form3.split(
                  form3.group(
                    form(s"extraStreams[$i].url"),
                    s"${tres("Link do vídeo", "Stream URL", "Enlace del video")} #${i + 1}",
                    half = true
                  )(
                    form3.input(_)
                  ),
                  form3.group(
                    form(s"extraStreams[$i].name"),
                    s"${tres("Nome do vídeo", "Stream name", "Nombre del video")} #${i + 1}",
                    half = true
                  )(
                    form3.input(_)
                  )
                )
            )
          )
        ),
        form3.fieldset(
          tres("Anotação", "Broadcaster note", "Nota"),
          toggle = tg.flatMap(_.tour.note).isDefined.some
        )(
          form3.group(
            form("note"),
            tres(
              "Só para quem organiza. O público não vê.",
              "Note for contributors. This is not shown to viewers.",
              "Solo para quien organiza. El público no la ve."
            )
          )(form3.textarea(_)(rows := 4))
        )
      )

  // showdrez-play
  private def nomeDaFonte(chave: String, nome: String)(using Context): String = chave match
    case "push" =>
      tres("Envio pela API ou upload de PGN", "API push or PGN upload", "Envío por la API o subida de PGN")
    case "url" =>
      tres(
        "Um link de PGN ou do LiveChess Cloud (DGT)",
        "Single PGN or LiveChess Cloud (DGT) URL",
        "Un enlace de PGN o de LiveChess Cloud (DGT)"
      )
    case "urls" => tres("Vários links de PGN", "Combine several PGN URLs", "Varios enlaces de PGN")
    case "ids" =>
      tres("Partidas do Showdrez (códigos)", "Showdrez game IDs", "Partidas de Showdrez (códigos)")
    case "users" => tres("Jogadores do Showdrez", "Showdrez usernames", "Jugadores de Showdrez")
    case _ => nome

  private def pontosPor(result: String, color: Color)(using Context): String =
    val brancas = color.white
    if result == "win" then
      if brancas then
        tres("Pontos por vitória de brancas", "Points for a win as white", "Puntos por ganar con blancas")
      else tres("Pontos por vitória de pretas", "Points for a win as black", "Puntos por ganar con negras")
    else if brancas then
      tres("Pontos por empate de brancas", "Points for a draw as white", "Puntos por empatar con blancas")
    else tres("Pontos por empate de pretas", "Points for a draw as black", "Puntos por empatar con negras")

  def semAutorizacao(using Context) =
    val titulo = tres(
      "Criar transmissões é só para contas autorizadas",
      "Creating broadcasts is for authorized accounts only",
      "Crear transmisiones es solo para cuentas autorizadas"
    )
    Page(titulo).css("bits.relay.form"):
      main(cls := "page page-small")(
        div(cls := "box box-pad")(
          boxTop(h1(titulo)),
          p(
            tres(
              "Você organiza torneios? Peça a autorização: diga o nome da sua conta, o torneio e a data.",
              "Do you organize tournaments? Ask for authorization: tell us your username, the tournament and the date.",
              "¿Organizas torneos? Pide la autorización: dinos el nombre de tu cuenta, el torneo y la fecha."
            )
          ),
          p(
            a(href := "/contact", cls := "button")(
              tres("Pedir autorização", "Ask for authorization", "Pedir autorización")
            ),
            " ",
            a(href := routes.RelayTour.help, cls := "button button-empty")(trb.aboutBroadcasts())
          )
        )
      )

  def autorizados(users: List[lila.core.LightUser], erro: Option[String])(using Context) =
    val titulo = tres("Autorizar organizadores", "Authorize organizers", "Autorizar organizadores")
    Page(titulo).css("bits.relay.form"):
      main(cls := "page page-menu")(
        pageMenu("autorizados"),
        div(cls := "page-menu__content box box-pad")(
          boxTop(h1(titulo)),
          standardFlash,
          p(
            tres(
              "Quem está nesta lista pode criar transmissões da comunidade. Só a equipe torna uma transmissão oficial.",
              "Accounts on this list can create community broadcasts. Only the team can make a broadcast official.",
              "Quien está en esta lista puede crear transmisiones de la comunidad. Solo el equipo las hace oficiales."
            )
          ),
          erro.map: nome =>
            flashMessage("failure")(
              tres("Conta não encontrada: ", "Account not found: ", "Cuenta no encontrada: "),
              nome
            ),
          postForm(cls := "form3 relay-autorizar", action := routes.RelayTour.autorizar)(
            form3.hidden("autorizar", "true"),
            input(
              tpe := "text",
              name := "username",
              cls := "form-control user-autocomplete",
              dataTag := "span",
              required,
              placeholder := trans.site.username.txt(),
              aria.label := trans.site.username.txt()
            ),
            submitButton(cls := "button")(tres("Autorizar", "Authorize", "Autorizar"))
          ),
          table(cls := "slist slist-pad")(
            tbody(
              if users.isEmpty then
                tr(
                  td(tres("Ninguém autorizado ainda.", "Nobody authorized yet.", "Nadie autorizado todavía."))
                )
              else
                users.map: u =>
                  tr(
                    td(lightUserLink(u)),
                    td(cls := "relay-autorizar__tirar"):
                      postForm(action := routes.RelayTour.autorizar)(
                        form3.hidden("username", u.name.value),
                        form3.hidden("autorizar", "false"),
                        submitButton(cls := "button button-red button-empty yes-no-confirm")(
                          tres("Retirar", "Remove", "Quitar")
                        )
                      )
                  )
            )
          )
        )
      )

  private def streamUrlExamples = ul(
    li("https://www.youtube.com/live/Lg0askmGqvo"),
    li("https://www.twitch.tv/tcec_chess_tv")
  )

  private def nameHelp = small(cls := "form-help relay-name-help text none", dataIcon := Icon.Language)

  private def image(t: RelayTour)(using ctx: Context) =
    form3.fieldset(tres("Imagem", "Image", "Imagen"), toggle = true.some):
      div(
        cls := "form-group relay-image-edit",
        data("post-url") := routes.RelayTour.image(t.id)
      )(
        ui.thumbnail(t.image, _.Size.Small)(
          cls := List("drop-target" -> true, "user-image" -> t.image.isDefined),
          attr("draggable") := "true"
        ),
        div(
          p(
            tres(
              "Envie uma imagem bonita do seu torneio.",
              "Upload a beautiful image to represent your tournament.",
              "Sube una imagen bonita de tu torneo."
            )
          ),
          p(
            tres(
              "A largura deve ser o dobro da altura. Tamanho recomendado: 1000x500.",
              "The image must be twice as wide as it is tall. Recommended resolution: 1000x500.",
              "El ancho debe ser el doble del alto. Tamaño recomendado: 1000x500."
            )
          ),
          p(
            tres(
              "Prefira o logo ou o cartaz do evento, e só use imagem que você tem direito de usar.",
              "The event logo or promo picture is preferred. Please ensure that you have the rights to use the image.",
              "Mejor el logo o el cartel del evento, y usa solo imágenes que tengas derecho a usar."
            )
          ),
          p(trans.streamer.maxSize(s"${lila.memo.PicfitApi.uploadMaxMb}MB.")),
          form3.file.selectImage()
        )
      )

  private def grouping(form: Form[RelayTourForm.Data], twg: RelayTour.WithGroupTours)(using Context) =
    val tour = twg.tour
    val isDisabled = tour.tier.isDefined && !Granter.opt(_.Relay)
    val disable = isDisabled.option(disabled)
    def scoreGroupInput(sgIndex: Int) =
      form3.group(
        form(s"grouping.scoreGroups[$sgIndex]"),
        s"${tres("Grupo de pontuação", "Score Group", "Grupo de puntuación")} ${sgIndex + 1}"
      )(
        form3.textarea(_)(rows := 1, spellcheck := "false", cls := "monospace", disable)
      )
    div(cls := "relay-form__grouping")(
      isDisabled.option:
        div(cls := "form-group"):
          span(dataIcon := Icon.CautionTriangle, cls := "text"):
            tres(
              "Esta transmissão é oficial. Para mudar algo aqui, fale com a equipe do Showdrez.",
              "This broadcast is now official. Please contact the Showdrez broadcast team to request changes.",
              "Esta transmisión es oficial. Para cambiar algo aquí, escribe al equipo de Showdrez."
            )
      ,
      form3.group(
        form("grouping.info.name"),
        tres("Opcional: nome do grupo", "Optional: Group name", "Opcional: nombre del grupo"),
        help = frag(
          tres(
            "Nome que junta as transmissões. Exemplo: Campeonato Cearense 2027",
            "Name of the overall group. Example: Dutch Championships 2025",
            "Nombre que une las transmisiones. Ejemplo: Campeonato Nacional 2027"
          )
        ).some
      )(
        form3.input(_)(disable)
      ),
      form3.group(
        form("grouping.info.tours"),
        tres(
          "Opcional: transmissões deste grupo",
          "Optional: Broadcasts part of this group",
          "Opcional: transmisiones de este grupo"
        ),
        help = frag( // do not translate
          tres(
            "Escolha entre as suas 20 transmissões mais recentes.",
            "Select tournaments from your 20 most recent broadcasts.",
            "Elige entre tus 20 transmisiones más recientes."
          ),
          br,
          tres(
            "Você pode pôr e tirar torneios.",
            "You can add and remove tournaments.",
            "Puedes añadir y quitar torneos."
          ),
          br,
          tres(
            "Arraste para mudar a ordem.",
            "You can also re-order tournaments by dragging.",
            "Arrastra para cambiar el orden."
          ),
          br,
          tres(
            "Se o torneio não estiver na lista, cole o link dele.",
            "If the tournament you want is not listed in the dropdown you can paste the link to the tournament.",
            "Si el torneo no está en la lista, pega su enlace."
          )
        ).some
      )(
        form3.textarea(_)(
          rows := 5,
          spellcheck := "false",
          cls := "monospace",
          disable
        )
      ),
      form3.group(
        form("grouping.scoreGroups"),
        tres(
          "Opcional: dividir em grupos de pontuação",
          "Optional: Divide the group into score groups",
          "Opcional: dividir en grupos de puntuación"
        ),
        help = frag(
          br,
          tres(
            "Um grupo de pontuação soma jogadores e partidas de duas ou mais transmissões.",
            "A score group combines players and games between two or more broadcasts.",
            "Un grupo de puntuación une jugadores y partidas de dos o más transmisiones."
          ),
          br,
          tres("Cada campo é um grupo.", "Each input defines a new score group.", "Cada campo es un grupo."),
          br,
          tres(
            "Só valem torneios deste grupo.",
            "Only tournaments that are part of this group can be used in score groups.",
            "Solo valen torneos de este grupo."
          ),
          br,
          tres(
            "Um torneio não pode estar em dois grupos.",
            "Score groups cannot overlap.",
            "Un torneo no puede estar en dos grupos."
          ),
          br,
          tres(
            "Pontuação, rating e desempates seguem o primeiro torneio de cada grupo.",
            "Settings for scores, rating diffs and tiebreaks are taken from the first tournament in each score group.",
            "Puntuación, rating y desempates siguen al primer torneo de cada grupo."
          )
        ).some
      )(field =>
        frag(
          errMsg(form("grouping")),
          (field.indexes.toList.nonEmptyOption.fold(scoreGroupInput(0))(_.map(scoreGroupInput)))
        )
      )
    )
