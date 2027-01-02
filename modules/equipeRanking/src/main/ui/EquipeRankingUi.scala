package lila.equipeRanking
package ui

import play.api.data.Form

import java.time.{ LocalDate, YearMonth }
import java.time.format.DateTimeFormatter

import lila.core.team.LightTeam
import lila.ui.*
import lila.ui.ScalatagsTemplate.{ *, given }

/* showdrez-play: telas do ranking da equipe. Estilo: ui/team/css/_ranking.scss e ui/user/css/_trofeu-equipe.scss */
final class EquipeRankingUi(helpers: Helpers):
  import helpers.{ *, given }
  import EscudoNaTela.{ mes as nomeDoMes, mesEAno }

  private val dia = DateTimeFormatter.ofPattern("dd/MM/yyyy")
  private def datas(t: Temporada)(using Translate) =
    def d(l: LocalDate) = tres(dia.format(l), showDate(l), dia.format(l))
    s"${d(t.inicio)} – ${d(t.fim)}"

  private def escudoGrande = span(cls := "eqr-escudo", aria("hidden") := "true")
  private def taca = span(cls := "eqr-taca", aria("hidden") := "true")

  // ---- abas ----

  def abas(eq: TeamId, noRanking: Boolean)(using Translate): Frag =
    st.nav(cls := "eqr-abas")(
      a(href := routes.Team.show(eq), cls := noRanking.not.option("active"))(
        tres("Equipe", "Team", "Equipo")
      ),
      a(href := routes.EquipeRanking.show(eq), cls := noRanking.option("active"))(
        tres("Ranking", "Ranking", "Ranking")
      )
    )

  // ---- página da equipe ----

  def naEquipe(eq: TeamId, p: Painel)(using Context): Frag =
    st.section(cls := "eqr eqr--equipe")(
      p.campeao.map(cartao),
      placar(eq, p, 5),
      a(cls := "eqr-mais", href := routes.EquipeRanking.show(eq))(
        tres("Ver o ranking completo »", "See the full ranking »", "Ver el ranking completo »")
      )
    )

  private def cartao(t: Trofeu)(using Translate): Option[Frag] =
    t.mes.map: m =>
      div(cls := "eqr-campeao")(
        escudoGrande,
        div(
          span(cls := "eqr-campeao__titulo")(
            tres(s"Campeão de ${nomeDoMes(m)}", s"${nomeDoMes(m)} champion", s"Campeón de ${nomeDoMes(m)}")
          ),
          strong(cls := "eqr-campeao__nome")(userIdLink(t.u.some, withOnline = false)),
          span(cls := "eqr-campeao__nota")(
            tres(
              "Fica com o escudo até a virada do mês",
              "Keeps the shield until the month turns",
              "Conserva el escudo hasta el cambio de mes"
            )
          )
        )
      )

  /* disputa do mês; ui/team/src/team.ranking.ts busca de novo a cada 30 segundos */
  def placar(eq: TeamId, p: Painel, nb: Int)(using Context): Frag =
    div(cls := "eqr-placar", data("url") := routes.EquipeRanking.placar(eq, nb))(placarMiolo(p, nb))

  def placarMiolo(p: Painel, nb: Int)(using Context): Frag = frag(
    h2(cls := "eqr-placar__titulo")(
      span(cls := "eqr-aovivo")(tres("ao vivo", "live", "en vivo")),
      tres(
        s"Disputa de ${nomeDoMes(p.mes)}",
        s"${nomeDoMes(p.mes)} race",
        s"Disputa de ${nomeDoMes(p.mes)}"
      )
    ),
    faltam(Regras.faltam(p.linhas)): (n, jogadores) =>
      tres(
        s"$n $jogadores para valer o escudo deste mês",
        s"$n more $jogadores needed for this month's shield to count",
        s"$n $jogadores para que valga el escudo de este mes"
      ),
    tabela(p.linhas, nb)
  )

  /* aviso do mínimo de jogadores; some quando o mínimo é atingido */
  private def faltam(n: Int)(texto: (String, String) => String)(using Translate): Option[Frag] =
    (n > 0).option:
      val um = n == 1
      p(cls := "eqr-faltam"):
        texto(
          tres(if um then "Falta 1" else s"Faltam $n", n.toString, if um then "Falta 1" else s"Faltan $n"),
          tres(
            if um then "jogador" else "jogadores",
            if um then "player" else "players",
            if um then "jugador" else "jugadores"
          )
        )

  // ---- tabela ----

  private def curto(longo: String, abreviado: String) =
    th(title := longo)(span(cls := "eqr-longo")(longo), span(cls := "eqr-curto")(abreviado))

  private def ordinal(n: Int)(using Translate): String =
    val en = n % 10 match
      case _ if n / 10 % 10 == 1 => "th"
      case 1 => "st"
      case 2 => "nd"
      case 3 => "rd"
      case _ => "th"
    tres(s"${n}º", s"$n$en", s"$n.º")

  def tabela(linhas: List[Linha], nb: Int)(using ctx: Context): Frag =
    if linhas.isEmpty then
      p(cls := "eqr-vazio")(
        tres(
          "Ainda não há torneio encerrado neste período.",
          "No finished tournament in this period yet.",
          "Todavía no hay torneos terminados en este período."
        )
      )
    else
      table(cls := "eqr-tabela slist")(
        thead:
          tr(
            th("#"),
            th(cls := "eqr-nome")(tres("Jogador", "Player", "Jugador")),
            curto(tres("Torneios", "Tournaments", "Torneos"), tres("Torn.", "Tourn.", "Torn.")),
            curto(tres("Pontos", "Points", "Puntos"), tres("Pts", "Pts", "Pts")),
            curto(tres("Vitórias", "Wins", "Victorias"), tres("Vit.", "Wins", "Vict.")),
            curto(
              tres("Melhor colocação", "Best place", "Mejor puesto"),
              tres("Melhor", "Best", "Mejor")
            )
          )
        ,
        tbody:
          linhas
            .take(nb)
            .zipWithIndex
            .map: (l, i) =>
              tr(
                cls := List(
                  "eqr-top" -> (i < 3),
                  s"eqr-top--${i + 1}" -> (i < 3),
                  "eqr-eu" -> ctx.userId.has(l.user)
                )
              )(
                td(cls := "eqr-pos")(i + 1),
                td(cls := "eqr-nome")(userIdLink(l.user.some, withOnline = false)),
                td(l.torneios),
                td(strong(Regras.mostraPontos(l.pontos))),
                td(l.vitorias),
                td(ordinal(l.melhor))
              )
      )

  // ---- página do ranking ----

  private def pagina(eq: LightTeam, titulo: String)(miolo: Frag*)(using Context) =
    Page(s"${eq.name} • $titulo")
      .css("team")
      .js(Esm("team.ranking"))
      .graph(
        title = s"$titulo · ${eq.name}",
        url = routeUrl(routes.EquipeRanking.show(eq.id)),
        description = tres(
          s"Classificação, campeão do mês e temporadas da equipe ${eq.name}",
          s"Standings, monthly champion and seasons of team ${eq.name}",
          s"Clasificación, campeón del mes y temporadas del equipo ${eq.name}"
        )
      ):
        main(cls := "page-small box eqr-pagina")(
          boxTop(h1(cls := "text", dataIcon := Icon.Group)(eq.name, teamFlair(eq))),
          abas(eq.id, noRanking = true),
          div(cls := "eqr eqr-miolo")(standardFlash, miolo)
        )

  private def periodos(eq: TeamId, atual: String)(using Translate) =
    div(cls := "eqr-periodos")(
      List(
        "mes" -> tres("Mês", "Month", "Mes"),
        "ano" -> tres("Ano", "Year", "Año"),
        "geral" -> tres("Geral", "All time", "General"),
        "temporadas" -> tres("Temporadas", "Seasons", "Temporadas")
      ).map: (k, nome) =>
        a(
          href :=
            (if k == "temporadas" then routes.EquipeRanking.temporadas(eq)
             else routes.EquipeRanking.show(eq, k)),
          cls := (k == atual).option("active")
        )(nome)
    )

  private def setas(antes: Option[Call], titulo: String, depois: Option[Call])(using Translate) =
    div(cls := "eqr-setas")(
      antes.fold(span())(c =>
        a(href := c, dataIcon := Icon.LessThan, ariaTitle(tres("Anterior", "Previous", "Anterior")))
      ),
      h2(titulo),
      depois.fold(span())(c =>
        a(href := c, dataIcon := Icon.GreaterThan, ariaTitle(tres("Próximo", "Next", "Siguiente")))
      )
    )

  def show(eq: LightTeam, periodo: Periodo, linhas: List[Linha], painel: Painel)(using Context) =
    pagina(eq, tres("Ranking", "Ranking", "Ranking"))(
      painel.campeao.map(cartao),
      periodos(eq.id, periodo.chave.takeWhile(_ != ':')),
      periodo match
        case Periodo.Mes(m) =>
          def ir(x: YearMonth) = routes.EquipeRanking.show(eq.id, "mes", x.toString.some)
          val atual = m == painel.mes
          frag(
            setas(ir(m.minusMonths(1)).some, mesEAno(m), atual.not.option(ir(m.plusMonths(1)))),
            if atual then placar(eq.id, painel, maxLinhas) else tabela(linhas, maxLinhas)
          )
        case Periodo.Ano(a) =>
          def ir(x: Int) = routes.EquipeRanking.show(eq.id, "ano", x.toString.some)
          frag(
            setas(ir(a - 1).some, a.toString, (a < painel.mes.getYear).option(ir(a + 1))),
            tabela(linhas, maxLinhas)
          )
        case _ => tabela(linhas, maxLinhas)
      ,
      p(cls := "eqr-regra")(
        tres(
          "Somam os pontos de todos os torneios da equipe, no dia em que terminam (horário de Brasília). Desempate: mais torneios vencidos, depois menos partidas. O escudo do mês só vale com pelo menos 5 jogadores diferentes.",
          "Adds up the points of every team tournament, on the day it ends (Brasília time). Tie-break: more tournaments won, then fewer games. The monthly shield needs at least 5 different players.",
          "Suma los puntos de todos los torneos del equipo, el día en que terminan (hora de Brasilia). Desempate: más torneos ganados, luego menos partidas. El escudo del mes solo vale con al menos 5 jugadores diferentes."
        )
      )
    )

  private val maxLinhas = 200

  // ---- temporadas ----

  def temporadas(eq: LightTeam, lista: List[(Temporada, Option[Trofeu])], lider: Boolean)(using Context) =
    pagina(eq, tres("Temporadas", "Seasons", "Temporadas"))(
      periodos(eq.id, "temporadas"),
      lider.option:
        a(
          cls := "button button-green text",
          dataIcon := Icon.PlusButton,
          href := routes.EquipeRanking.nova(eq.id)
        )(tres("Nova temporada", "New season", "Nueva temporada"))
      ,
      if lista.isEmpty then
        p(cls := "eqr-vazio")(
          tres("Nenhuma temporada ainda.", "No seasons yet.", "Todavía no hay temporadas.")
        )
      else
        div(cls := "eqr-temporadas")(
          lista.map: (t, campeao) =>
            a(cls := "eqr-temporada", href := routes.EquipeRanking.temporada(eq.id, t._id))(
              taca,
              div(
                strong(t.nome),
                span(datas(t)),
                campeao match
                  case Some(c) =>
                    span(cls := "eqr-temporada__campeao")(
                      tres("Campeão: ", "Champion: ", "Campeón: "),
                      titleNameOrId(c.u)
                    )
                  case None => span(situacao(t))
              )
            )
        )
    )

  private def situacao(t: Temporada)(using Translate) =
    if !t.aberta then tres("Encerrada", "Finished", "Terminada")
    else if t.inicio.isAfter(Regras.hoje(nowInstant)) then tres("Vai começar", "Upcoming", "Por comenzar")
    else tres("Em andamento", "In progress", "En curso")

  def temporada(
      eq: LightTeam,
      t: Temporada,
      etapa: Option[Etapa],
      linhas: List[Linha],
      torneios: List[TorneioDaEquipe],
      campeao: Option[Trofeu],
      faltamNaTemporada: Int,
      lider: Boolean
  )(using Context) =
    pagina(eq, t.nome)(
      periodos(eq.id, "temporadas"),
      div(cls := "eqr-cabeca")(
        taca,
        div(h2(t.nome), p(datas(t), " · ", situacao(t)))
      ),
      campeao.map: c =>
        div(cls := "eqr-campeao")(
          span(cls := "eqr-taca eqr-taca--grande", aria("hidden") := "true"),
          div(
            span(cls := "eqr-campeao__titulo")(
              tres("Campeão da temporada", "Season champion", "Campeón de la temporada")
            ),
            strong(cls := "eqr-campeao__nome")(userIdLink(c.u.some, withOnline = false)),
            span(cls := "eqr-campeao__nota")(t.nome)
          )
        ),
      t.aberta.so:
        faltam(faltamNaTemporada): (n, jogadores) =>
          tres(
            s"$n $jogadores para valer o troféu desta temporada",
            s"$n more $jogadores needed for this season's trophy to count",
            s"$n $jogadores para que valga el trofeo de esta temporada"
          )
      ,
      (!t.aberta && campeao.isEmpty).option:
        p(cls := "eqr-faltam")(
          tres(
            "Temporada sem campeão: não chegou a 5 jogadores diferentes.",
            "No champion this season: it did not reach 5 different players.",
            "Temporada sin campeón: no llegó a 5 jugadores diferentes."
          )
        )
      ,
      t.etapas.nonEmpty.option:
        div(cls := "eqr-periodos eqr-etapas")(
          a(href := routes.EquipeRanking.temporada(eq.id, t._id), cls := etapa.isEmpty.option("active"))(
            tres("Temporada inteira", "Whole season", "Temporada completa")
          ),
          t.etapas.map: e =>
            a(
              href := routes.EquipeRanking.temporada(eq.id, t._id, e.id.some),
              cls := etapa.exists(_.id == e.id).option("active")
            )(e.nome)
        )
      ,
      tabela(linhas, maxLinhas),
      torneios.nonEmpty.option:
        frag(
          h2(cls := "eqr-subtitulo")(tres("Torneios", "Tournaments", "Torneos")),
          ul(cls := "eqr-torneios")(
            torneios.map: x =>
              li(
                a(
                  href := (if x.tipo == "arena" then routes.Tournament.show(TourId(x._id))
                           else routes.Swiss.show(SwissId(x._id)))
                )(x.nome),
                " ",
                span(dia.format(Regras.hoje(x.fim)))
              )
          )
        )
      ,
      p(cls := "eqr-regra")(
        tres(
          "Soma os pontos dos torneios desta temporada, sem descarte. O troféu só vale com pelo menos 5 jogadores diferentes.",
          "Adds up the points of this season's tournaments; no results are dropped. The trophy needs at least 5 different players.",
          "Suma los puntos de los torneos de esta temporada, sin descartes. El trofeo solo vale con al menos 5 jugadores diferentes."
        )
      ),
      (lider && t.aberta).option:
        div(cls := "eqr-acoes")(
          a(cls := "button button-empty", href := routes.EquipeRanking.editar(eq.id, t._id))(
            tres("Editar temporada", "Edit season", "Editar temporada")
          ),
          postForm(action := routes.EquipeRanking.encerrar(eq.id, t._id)):
            submitButton(
              cls := "button yes-no-confirm",
              title :=
                (if faltamNaTemporada > 0 then
                   tres(
                     "Encerrar a temporada SEM campeão? Ela ainda não tem 5 jogadores diferentes. Não dá para desfazer.",
                     "End the season WITHOUT a champion? It does not have 5 different players yet. This cannot be undone.",
                     "¿Terminar la temporada SIN campeón? Aún no tiene 5 jugadores diferentes. No se puede deshacer."
                   )
                 else
                   tres(
                     "Encerrar a temporada e entregar o troféu? Não dá para desfazer.",
                     "End the season and award the trophy? This cannot be undone.",
                     "¿Terminar la temporada y entregar el trofeo? No se puede deshacer."
                   ))
            )(tres("Encerrar temporada", "End season", "Terminar temporada"))
        )
    )

  def formulario(eq: LightTeam, form: Form[TemporadaForm.Dados], t: Option[Temporada])(using Context) =
    val titulo = t.fold(tres("Nova temporada", "New season", "Nueva temporada"))(_.nome)
    pagina(eq, titulo)(
      h2(titulo),
      postForm(
        cls := "form3",
        action := t.fold(routes.EquipeRanking.criar(eq.id))(x => routes.EquipeRanking.gravar(eq.id, x._id))
      )(
        form3.globalError(form),
        form3.group(form("nome"), tres("Nome da temporada", "Season name", "Nombre de la temporada"))(
          form3.input(_)(required, placeholder := tres("Temporada 2027", "2027 season", "Temporada 2027"))
        ),
        form3.split(
          form3.group(form("de"), tres("Começa em", "Starts on", "Comienza el"), half = true)(
            form3.input(_, typ = "date")(required)
          ),
          form3.group(
            form("ate"),
            tres("Termina em", "Ends on", "Termina el"),
            half = true,
            help = frag(
              tres(
                "No dia seguinte ela se encerra sozinha e o campeão ganha o troféu, se todos os torneios já tiverem acabado e houver pelo menos 5 jogadores diferentes.",
                "The day after, it ends by itself and the champion gets the trophy, once all its tournaments are over and with at least 5 different players.",
                "Al día siguiente se cierra sola y el campeón recibe el trofeo, si todos los torneos ya terminaron y hay al menos 5 jugadores diferentes."
              )
            ).some
          )(form3.input(_, typ = "date")(required))
        ),
        t.map(_.etapas)
          .filter(_.nonEmpty)
          .map: etapas =>
            div(cls := "form-group")(
              label(cls := "form-label")(tres("Etapas", "Stages", "Etapas")),
              etapas.zipWithIndex.map: (e, i) =>
                div(cls := "eqr-etapa")(
                  form3.hidden(s"etapas[$i].id", e.id),
                  st.input(
                    name := s"etapas[$i].nome",
                    value := form(s"etapas[$i].nome").value.getOrElse(e.nome),
                    cls := "form-control",
                    maxlength := 40,
                    aria("label") := e.nome
                  )
                ),
              small(cls := "form-help")(
                tres(
                  "Deixe em branco para retirar uma etapa que ainda não tem torneio.",
                  "Leave blank to remove a stage that has no tournaments yet.",
                  "Déjala en blanco para quitar una etapa que aún no tiene torneos."
                )
              )
            ),
        form3.group(
          form("novas"),
          if t.isEmpty then tres("Etapas (opcional)", "Stages (optional)", "Etapas (opcional)")
          else tres("Novas etapas (opcional)", "New stages (optional)", "Nuevas etapas (opcional)"),
          help = frag(tres("Uma por linha.", "One per line.", "Una por línea.")).some
        )(f =>
          form3.textarea(f)(
            rows := 4,
            placeholder := tres("1ª etapa\n2ª etapa", "Stage 1\nStage 2", "Etapa 1\nEtapa 2")
          )
        ),
        form3.actions(
          a(
            href := t.fold(routes.EquipeRanking.temporadas(eq.id))(x =>
              routes.EquipeRanking.temporada(eq.id, x._id)
            )
          )(trans.site.cancel()),
          form3.submit(trans.site.save())
        )
      ),
      t.map: x =>
        postForm(action := routes.EquipeRanking.apagar(eq.id, x._id)):
          submitButton(
            cls := "button button-empty button-red yes-no-confirm",
            title := tres("Apagar esta temporada?", "Delete this season?", "¿Eliminar esta temporada?")
          )(trans.site.delete())
    )

  // ---- configurações da equipe ----

  def ajustes(eq: TeamId, ligado: Boolean, escondeMembros: Boolean)(using Context): Frag =
    st.section(cls := "eqr-ajustes")(
      h2(tres("Ranking da equipe", "Team ranking", "Ranking del equipo")),
      p(
        tres(
          "Classificação do mês, do ano e geral com todos os torneios da equipe, escudo dourado para o campeão do mês e temporadas com troféu. Escudo e troféu exigem pelo menos 5 jogadores diferentes.",
          "Monthly, yearly and all-time standings from every team tournament, a golden shield for the monthly champion, and seasons with a trophy. Shield and trophy need at least 5 different players.",
          "Clasificación del mes, del año y general con todos los torneos del equipo, escudo dorado para el campeón del mes y temporadas con trofeo. El escudo y el trofeo exigen al menos 5 jugadores diferentes."
        )
      ),
      escondeMembros.option:
        p(cls := "form-help")(
          tres(
            "Como esta equipe esconde a lista de membros, só os membros veem o ranking, e o escudo e os troféus não aparecem fora dela.",
            "Since this team hides its member list, only members see the ranking, and the shield and trophies don't show outside of it.",
            "Como este equipo oculta su lista de miembros, solo los miembros ven el ranking, y el escudo y los trofeos no aparecen fuera de él."
          )
        )
      ,
      postForm(action := routes.EquipeRanking.ligar(eq, !ligado))(
        submitButton(
          cls := List("button" -> true, "button-empty button-red" -> ligado, "button-green" -> !ligado)
        )(
          if ligado then tres("Desligar o ranking", "Turn the ranking off", "Desactivar el ranking")
          else tres("Ligar o ranking", "Turn the ranking on", "Activar el ranking")
        ),
        ligado.option:
          a(cls := "button button-empty", href := routes.EquipeRanking.temporadas(eq))(
            tres("Temporadas", "Seasons", "Temporadas")
          )
      )
    )

  // ---- "Vale para", na criação e edição do torneio ----

  /* com mais de uma equipe possível (arena), ui/bits/src/valePara.ts mostra só as opções da equipe escolhida */
  def valePara(abertas: List[Temporada], atual: Option[String])(using Context): Option[Frag] =
    abertas.nonEmpty.option:
      form3.fieldset(tres("Ranking da equipe", "Team ranking", "Ranking del equipo"), toggle = true.some)(
        cls := "vale-para",
        div(cls := "form-group")(
          label(cls := "form-label", `for` := "vale-para")(tres("Vale para", "Counts towards", "Vale para")),
          st.select(st.id := "vale-para", name := EquipeRankingUi.campo, cls := "form-control")(
            st.option(value := "")(tres("Nenhuma", "None", "Ninguna")),
            for
              t <- abertas
              (v, nome) <- (t._id -> t.nome) ::
                t.etapas.map(e => s"${t._id}:${e.id}" -> s"${t.nome} — ${e.nome}")
            yield st.option(value := v, data("equipe") := t.eq, atual.has(v).option(selected))(nome)
          ),
          small(cls := "form-help")(
            tres(
              "Todo torneio da equipe conta para o mês, o ano e o geral. Escolha uma temporada se ele também valer para ela.",
              "Every team tournament counts for the month, the year and all time. Pick a season if it also counts towards one.",
              "Todo torneo del equipo cuenta para el mes, el año y el general. Elige una temporada si también vale para ella."
            )
          )
        )
      )

  // ---- perfil ----

  def noPerfil(trofeus: List[Trofeu])(using Translate): Option[Frag] =
    trofeus.nonEmpty.option:
      val (a, b) = trofeus.splitAt(6)
      div(cls := "trofeus-equipe")(
        a.map(trofeu),
        b.nonEmpty.option:
          details(
            summary(tres(s"Mais ${b.size}", s"${b.size} more", s"${b.size} más")),
            div(cls := "trofeus-equipe")(b.map(trofeu))
          )
      )

  private def trofeu(t: Trofeu)(using Translate): Frag =
    a(
      href := t.mes.fold(routes.EquipeRanking.temporada(t.eq, t._id.stripPrefix(Trofeu.idDaTemporada("")))):
        m => routes.EquipeRanking.show(t.eq, "mes", m.toString.some)
      ,
      cls := s"trofeu-equipe trofeu-equipe--${t.tipo}"
    )(
      span(cls := (if t.mes.isDefined then "eqr-escudo" else "eqr-taca"), aria("hidden") := "true"),
      span(
        strong(
          t.mes.fold(tres(s"Campeão · ${t.chave}", s"Champion · ${t.chave}", s"Campeón · ${t.chave}")): m =>
            tres(s"Campeão de ${mesEAno(m)}", s"${mesEAno(m)} champion", s"Campeón de ${mesEAno(m)}")
        ),
        em(t.eqNome)
      )
    )

object EquipeRankingUi:
  val campo = "valeTemporada"
