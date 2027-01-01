package lila.title

import com.softwaremill.macwire.*

import lila.core.config.CollName
import lila.core.lilaism.Lilaism.*
import lila.core.user.PublicFideIdOf

@Module
final class Env(
    db: lila.db.Db,
    picfitApi: lila.memo.PicfitApi,
    cacheApi: lila.memo.CacheApi,
    baseUrl: lila.core.config.BaseUrl,
    userApi: lila.core.user.UserApi
)(using lila.core.i18n.Translator)(using
    ec: Executor,
    scheduler: Scheduler,
    mat: org.apache.pekko.stream.Materializer
):

  private val requestColl = db(CollName("title_request"))

  // showdrez-play: fotos do pedido no MongoDB (ver TitleImageStore)
  private val imageStore = TitleImageStore(db(CollName("title_image")))
  lila.common.Bus.sub[lila.core.user.UserDelete](del => imageStore.deleteByUser(del.id))

  val api = wire[TitleApi]

  val fideIdOf: PublicFideIdOf = api.publicTitle.fideId
  given publicTitleOf: lila.core.user.PublicTitleOf = api.publicTitle.get

  val form = TitleForm

  scheduler.scheduleWithFixedDelay(25.minutes, 113.minutes)(() => api.cleanupOldPics)
