package lila.coach

import com.softwaremill.macwire.*

import lila.core.config.*

@Module
final class Env(
    perfsRepo: lila.core.user.PerfsRepo,
    userRepo: lila.core.user.UserRepo,
    userApi: lila.core.user.UserApi,
    flagApi: lila.core.user.FlagApi,
    cacheApi: lila.memo.CacheApi,
    db: lila.db.Db,
    picfitApi: lila.memo.PicfitApi,
    picfitUrl: lila.memo.PicfitUrl,
    appConfig: play.api.Configuration
)(using Executor, Scheduler):

  private lazy val coachColl = db(CollName("coach"))

  // showdrez-play: a página de treinadores (futura "Encontre um professor") fica desligada até
  // showdrez.coach.enabled = true no lila.conf
  val ligado: Boolean = appConfig.getOptional[Boolean]("showdrez.coach.enabled").getOrElse(false)

  lazy val api = wire[CoachApi]

  lazy val pager = wire[CoachPager]

  lazy val jsonView = wire[CoachJsonView]

  lila.common.Bus.sub[lila.core.game.FinishGame]:
    case lila.core.game.FinishGame(game, users) if game.rated.yes =>
      if lila.rating.PerfType.standardSet(game.perfKey)
      then users.foreach(u => u.foreach(u => api.updateRatingFromDb(u._1)))
