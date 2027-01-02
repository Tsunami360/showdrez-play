package views.equipeRanking

// showdrez-play: encaixe do ranking da equipe nas telas do lila. O conteúdo está em modules/equipeRanking.

import lila.app.UiEnv.{ *, given }
import lila.equipeRanking.ui.EquipeRankingUi

lazy val ui = EquipeRankingUi(helpers)
export ui.noPerfil

private def api = env.equipeRanking.api
private given Executor = env.executor

def podeVer(team: lila.team.Team)(using ctx: Context): Fu[Boolean] =
  if team.isClas then fuccess(false)
  else if team.publicMembers || Granter.opt(_.ManageTeam) then fuccess(true)
  else ctx.useMe(env.team.api.isMember(team.id))

/* página da equipe: abas + cartão do campeão + placar. None se o ranking está desligado */
def naEquipe(team: lila.team.Team)(using Context): Fu[Option[(Frag, Frag)]] =
  team.enabled.so:
    podeVer(team).flatMap:
      if _ then api.painel(team.id).map(_.map(p => ui.abas(team.id, false) -> ui.naEquipe(team.id, p)))
      else fuccess(none)

def ajustes(team: lila.team.Team)(using Context): Fu[Option[Frag]] =
  (team.enabled && !team.isClas).so:
    api.ativo(team.id).map(l => ui.ajustes(team.id, l, !team.publicMembers).some)

/* campo "Vale para" do formulário de torneio; torneio: o que está sendo editado */
def valePara(equipes: Iterable[TeamId], torneio: Option[String])(using ctx: Context): Fu[Option[Frag]] = for
  abertas <- api.abertas(equipes)
  atual <- abertas.nonEmpty.so(torneio.so(api.valeDe))
yield ui.valePara(abertas, enviado.orElse(atual.map(_.valor)))

/* grava a escolha; sem o campo no formulário (API, equipe sem temporada) nada muda */
def gravaVale(torneio: String, equipe: Option[TeamId])(using ctx: Context)(using Me): Funit =
  (equipe, enviado).tupled.so: (eq, valor) =>
    env.team.api.isGranted(eq, _.Tour).flatMap(_.so(api.gravaVale(torneio, eq, valor)))

private def enviado(using ctx: Context): Option[String] = ctx match
  case b: lila.api.BodyContext[?] =>
    b.body.body match
      case c: play.api.mvc.AnyContent =>
        c.asFormUrlEncoded.flatMap(_.get(EquipeRankingUi.campo)).flatMap(_.headOption)
      case _ => none
  case _ => none
