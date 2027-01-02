package lila.equipeRanking

import com.softwaremill.macwire.*

import lila.common.{ Bus, LilaScheduler }

/* showdrez-play: RANKING DA EQUIPE (classificação, escudo do campeão do mês, temporadas).
 * Módulo nosso, separado do lila: lê as coleções do lila (Fontes.scala) e grava só nas suas, equipe_ranking*. */
@Module
final class Env(
    db: lila.db.Db,
    userApi: lila.core.user.UserApi,
    lightUserApi: lila.core.user.LightUserApi,
    cacheApi: lila.memo.CacheApi
)(using Executor)(using scheduler: Scheduler):

  val api = EquipeRankingApi(EquipeRankingColls(db), Fontes(db), userApi, lightUserApi, cacheApi)

  api.criaIndices().logFailure(logger)
  api.recarregaEscudos().logFailure(logger)

  Bus.sub[lila.core.tournament.leaderboard.TourEntries]: e =>
    e.entries.headOption.foreach(t => api.registra("arena", t.tourId.value).logFailure(logger))

  Bus.sub[lila.core.swiss.SwissFinish]: s =>
    api.registra("suico", s.id.value).logFailure(logger)

  Bus.sub[lila.core.mod.MarkCheater]: m =>
    if m.value then marcada(m.userId)
  Bus.sub[lila.core.mod.MarkBooster]: m =>
    if m.value then marcada(m.userId)

  // espera a marca ser gravada na conta
  private def marcada(user: UserId): Unit =
    scheduler.scheduleOnce(5.seconds)(api.refazTrofeusDe(user).logFailure(logger))

  Bus.sub[lila.core.user.UserDelete]: d =>
    api.esquece(d.id).logFailure(logger)

  LilaScheduler("equipeRanking.rotina", _.Every(1.minute), _.AtMost(5.minutes), _.Delay(90.seconds)):
    api.rotina()
