package controllers

import play.api.mvc.Result

import java.time.YearMonth

import lila.app.{ *, given }
import lila.core.team.LightTeam
import lila.equipeRanking.{ Periodo, Regras, Temporada, TemporadaForm }
import lila.team.Team as TeamModel

/* showdrez-play: ranking da equipe (módulo equipeRanking) */
final class EquipeRanking(env: Env) extends LilaController(env):

  import env.equipeRanking.api
  import views.equipeRanking.ui

  private given Conversion[TeamModel, LightTeam] = _.light

  def show(id: TeamId, de: String, qual: Option[String]) = Open:
    ComRanking(id): team =>
      Found(api.painel(team.id)): painel =>
        val periodo = de match
          case "ano" =>
            Periodo.Ano(qual.flatMap(_.toIntOption).filter(a => a > 2000 && a < 2200) | painel.mes.getYear)
          case "geral" => Periodo.Geral
          case _ =>
            Periodo.Mes(qual.flatMap(m => scala.util.Try(YearMonth.parse(m)).toOption) | painel.mes)
        for
          linhas <-
            if periodo == Periodo.Mes(painel.mes) then fuccess(painel.linhas)
            else api.classificacao(team.id, periodo)
          page <- renderPage(ui.show(team, periodo, linhas, painel))
        yield Ok(page)

  def placar(id: TeamId, nb: Int) = Open:
    ComRanking(id): team =>
      Found(api.painel(team.id)): painel =>
        Ok.snip(ui.placarMiolo(painel, nb.atLeast(1).atMost(200)))

  def temporadas(id: TeamId) = Open:
    ComRanking(id): team =>
      for
        lista <- api.temporadas(team.id)
        com <- lista.sequentially(t => api.campeaoDa(t).map(t -> _))
        _ <- env.user.lightUserApi.preloadMany(com.flatMap(_._2.map(_.u)))
        lider <- souLider(team)
        page <- renderPage(ui.temporadas(team, com, lider))
      yield Ok(page)

  def temporada(id: TeamId, t: String, etapa: Option[String]) = Open:
    ComRanking(id): team =>
      Found(api.temporada(team.id, t)): temporada =>
        val e = etapa.flatMap(temporada.etapa)
        for
          linhas <- api.classificacao(team.id, Periodo.DaTemporada(temporada._id, e.map(_.id)))
          todos <-
            if e.isEmpty then fuccess(linhas)
            else api.classificacao(team.id, Periodo.DaTemporada(temporada._id, none))
          torneios <- api.torneiosDe(temporada, e.map(_.id))
          campeao <- api.campeaoDa(temporada)
          _ <- env.user.lightUserApi.preloadMany(campeao.map(_.u).toList)
          lider <- souLider(team)
          page <- renderPage(
            ui.temporada(team, temporada, e, linhas, torneios, campeao, Regras.faltam(todos), lider)
          )
        yield Ok(page)

  def nova(id: TeamId) = Auth { ctx ?=> _ ?=>
    ComoLider(id): team =>
      Ok.page(ui.formulario(team, TemporadaForm.form, none))
  }

  def criar(id: TeamId) = AuthBody { ctx ?=> _ ?=>
    ComoLider(id): team =>
      bindForm(TemporadaForm.form)(
        err => BadRequest.page(ui.formulario(team, err, none)),
        dados =>
          for t <- api.cria(team.id, dados)
          yield
            modera(team, dados)
            Redirect(routes.EquipeRanking.temporada(team.id, t._id)).flashSuccess
      )
  }

  def editar(id: TeamId, t: String) = Auth { ctx ?=> _ ?=>
    ComTemporadaAberta(id, t): (team, temporada) =>
      Ok.page(ui.formulario(team, TemporadaForm.de(temporada), temporada.some))
  }

  def gravar(id: TeamId, t: String) = AuthBody { ctx ?=> _ ?=>
    ComTemporadaAberta(id, t): (team, temporada) =>
      bindForm(TemporadaForm.form)(
        err => BadRequest.page(ui.formulario(team, err, temporada.some)),
        dados =>
          for _ <- api.edita(temporada, dados)
          yield
            modera(team, dados)
            Redirect(routes.EquipeRanking.temporada(team.id, t)).flashSuccess
      )
  }

  def encerrar(id: TeamId, t: String) = Auth { ctx ?=> _ ?=>
    ComTemporadaAberta(id, t): (team, temporada) =>
      for ok <- api.encerra(temporada)
      yield
        val volta = Redirect(routes.EquipeRanking.temporada(team.id, t))
        if ok then volta.flashSuccess
        else
          volta.flashFailure:
            lila.core.i18n.tres(
              "Ainda há torneio desta temporada por acabar.",
              "Some tournaments of this season are not over yet.",
              "Todavía hay torneos de esta temporada sin terminar."
            )
  }

  def apagar(id: TeamId, t: String) = Auth { ctx ?=> _ ?=>
    ComTemporadaAberta(id, t): (team, temporada) =>
      for ok <- api.apaga(temporada)
      yield
        if ok then Redirect(routes.EquipeRanking.temporadas(team.id)).flashSuccess
        else
          Redirect(routes.EquipeRanking.temporada(team.id, t)).flashFailure:
            lila.core.i18n.tres(
              "Esta temporada já tem torneios e não pode ser apagada.",
              "This season already has tournaments and can't be deleted.",
              "Esta temporada ya tiene torneos y no se puede eliminar."
            )
  }

  def ligar(id: TeamId, sim: Boolean) = Auth { ctx ?=> _ ?=>
    ComEquipeDoLider(id): team =>
      for _ <- if sim then api.liga(team.id) else api.desliga(team.id)
      yield Redirect(
        if sim then routes.EquipeRanking.show(team.id) else routes.Team.edit(team.id)
      ).flashSuccess
  }

  // nome de temporada aparece no perfil do campeão: passa pelo mesmo filtro das descrições de equipe
  private def modera(team: TeamModel, d: TemporadaForm.Dados)(using Me) =
    env.report.api
      .automodComms((d.nome :: d.nomesNovos).mkString("\n"), routes.EquipeRanking.temporadas(team.id).url)
      .discard

  private def souLider(team: TeamModel)(using ctx: Context): Fu[Boolean] =
    ctx.useMe(env.team.api.isGranted(team.id, _.Settings))

  /* equipe aberta, com o ranking ligado, e cujos membros esta pessoa pode ver */
  private def ComRanking(id: TeamId)(f: TeamModel => Fu[Result])(using ctx: Context): Fu[Result] =
    Found(env.team.api.teamEnabled(id)): team =>
      views.equipeRanking
        .podeVer(team)
        .flatMap:
          if _ then api.ativo(team.id).flatMap(if _ then f(team) else notFound)
          else authorizationFailed

  private def ComEquipeDoLider(id: TeamId)(f: TeamModel => Fu[Result])(using Context): Fu[Result] =
    Found(env.team.api.teamEnabled(id).map(_.filterNot(_.isClas))): team =>
      souLider(team).flatMap:
        if _ then f(team) else Redirect(routes.Team.show(team.id))

  private def ComoLider(id: TeamId)(f: TeamModel => Fu[Result])(using Context): Fu[Result] =
    ComEquipeDoLider(id): team =>
      api.ativo(team.id).flatMap(if _ then f(team) else notFound)

  private def ComTemporadaAberta(id: TeamId, t: String)(f: (TeamModel, Temporada) => Fu[Result])(using
      Context
  ): Fu[Result] =
    ComoLider(id): team =>
      Found(api.temporada(team.id, t).map(_.filter(_.aberta)))(f(team, _))
