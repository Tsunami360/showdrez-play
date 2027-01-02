package lila.title

import chess.FideId
import reactivemongo.api.bson.*

import lila.core.{ LightUser, SeloTreinador }
import lila.core.config.BaseUrl
import lila.core.i18n.{ Translate, Translator, tres }
import lila.core.id.TitleRequestId
import lila.core.msg.SystemMsg
import lila.core.perm.Granter
import lila.core.user.{ PublicTitle, RealName, UserApi }
import lila.db.dsl.{ *, given }
import lila.memo.{ CacheApi, PicfitApi }
import lila.ui.SeloNaTela.nomeNaTela

final class TitleApi(
    coll: Coll,
    imageStore: TitleImageStore, // showdrez-play: fotos no MongoDB, não no picfit
    cacheApi: CacheApi,
    baseUrl: BaseUrl,
    userApi: UserApi
)(using Executor)(using translator: Translator):

  import TitleRequest.*

  private given BSONDocumentHandler[FormData] = Macros.handler
  given lila.db.BSON[Status] with
    def reads(r: lila.db.BSON.Reader) =
      r.str("n") match
        case "pending" => Status.pending(r.strD("t"))
        case "approved" => Status.approved
        case "rejected" => Status.rejected
        case "feedback" => Status.feedback(r.str("t"))
        case "imported" => Status.imported
        case "removed" => Status.removed
        case _ => Status.building
    def writes(w: lila.db.BSON.Writer, s: Status) =
      s.textOpt match
        case Some(t) => bdoc("n" -> s.name, "t" -> t)
        case None => bdoc("n" -> s.name)
  private given BSONDocumentHandler[StatusAt] = Macros.handler
  private given BSONDocumentHandler[TitleRequest] = Macros.handler
  private val statusField = "history.0.status"
  private val updatedAtField = "history.0.at"

  // showdrez-play: o pedido de título e o de selo de treinador andam separados
  def getCurrent(deTreinador: Boolean)(using me: Me): Fu[Option[TitleRequest]] =
    coll
      .find(bdoc("userId" -> me.userId, "imported".neq(true), "data.selo".exists(deTreinador)))
      .sort(sort.desc(updatedAtField))
      .one[TitleRequest]

  def getForMe(id: TitleRequestId)(using me: Me): Fu[Option[TitleRequest]] =
    coll
      .byId[TitleRequest](id)
      .map:
        _.filter(
          _.userId.is(me) || Granter(_.TitleRequest)
        ) // showdrez-play: quem aprova títulos, sem exigir Admin

  def allOf(u: User): Fu[List[TitleRequest]] =
    coll.list[TitleRequest](bdoc("userId" -> u.id))

  def findSimilar(req: TitleRequest): Fu[List[TitleRequest]] =
    val search = List(
      ("data.realName" -> BSONString(req.data.realName.value)).some,
      req.data.fideId.map(id => "data.fideId" -> BSONInteger(id.value))
    ).flatten.map: (k, v) =>
      bdoc(k -> v)
    coll
      .find(or(search*) ++ bdoc("userId".neq(req.userId), statusField -> nin(Status.building)))
      .sort(sort.desc(updatedAtField))
      .cursor[TitleRequest]()
      .list(30)

  def create(data: FormData)(using me: Me): Fu[TitleRequest] =
    val req = TitleRequest.make(me.userId, data)
    coll.insert.one(req).inject(req)

  def update(req: TitleRequest, data: FormData): Fu[TitleRequest] =
    val newReq = req.update(data)
    coll.update.one(bid(req.id), newReq).inject(newReq)

  def delete(req: TitleRequest): Funit = for
    _ <- image.deleteAll(req) // showdrez-play: cancelar apaga as fotos
    _ <- coll.delete.one(bid(req.id)).void
  yield ()

  def countPending: Fu[Int] =
    coll.countSel(bdoc(s"$statusField.n" -> Status.pending.toString))

  def queue(nb: Int): Fu[List[TitleRequest]] =
    coll
      .find(bdoc(s"$statusField.n" -> Status.pending.toString))
      .sort(sort.asc(updatedAtField))
      .cursor[TitleRequest]()
      .list(nb)

  def process(req: TitleRequest, data: TitleForm.ProcessData): Fu[TitleRequest] =
    val newReq = req.pushStatus(data.status)
    newReq.status match
      case Status.feedback(feedback) => sendFeedback(req, feedback)
      case Status.approved => req.data.selo.so(avisaSelo(req.userId, _, aprovado = true))
      case Status.rejected => req.data.selo.so(avisaSelo(req.userId, _, aprovado = false))
      case _ =>
    for
      _ <- coll.update.one(bid(req.id), newReq)
      // showdrez-play (LGPD): aprovado ou recusado, as fotos são apagadas na hora
      done <- (newReq.status.is(_.approved) || newReq.status.is(_.rejected)) match
        case true => image.deleteAll(newReq)
        case false => fuccess(newReq)
    yield done

  // showdrez-play: selo aprovado e depois retirado (pela administração ou pela própria pessoa)
  def marcarRetirado(req: TitleRequest): Funit =
    coll.update.one(bid(req.id), req.pushStatus(Status.removed)).void

  def treinadores(nb: Int): Fu[List[TitleRequest]] =
    coll
      .find(bdoc(s"$statusField.n" -> Status.approved.toString, "data.selo".exists(true)))
      .sort(sort.desc(updatedAtField))
      .cursor[TitleRequest]()
      .list(nb)

  /* quando o selo que a pessoa usa hoje foi aprovado (linha do perfil) */
  def seloAprovadoEm(user: User): Fu[Option[Instant]] = user.selo.so: selo =>
    coll
      .find(
        bdoc("userId" -> user.id, s"$statusField.n" -> Status.approved.toString, "data.selo" -> selo.sigla)
      )
      .sort(sort.desc(updatedAtField))
      .one[TitleRequest]
      .dmap(_.map(_.history.head.at))

  def tryAgain(req: TitleRequest) =
    coll.update.one(bid(req.id), req.tryAgain).void

  def publicUserOf(fideId: FideId): Fu[Option[User]] = for
    ids <- coll.secondary.primitive[UserId](
      bdoc(
        "data.fideId" -> fideId,
        s"$statusField.n" -> Status.approved.toString,
        "data.public" -> true,
        "data.selo".exists(false)
      ),
      sort.desc(updatedAtField),
      "userId"
    )
    users <- userApi.enabledByIds(ids)
  yield users.sortBy(u => u.seenAt | u.createdAt).lastOption

  object publicTitle:

    private val cache =
      cacheApi[UserId, Option[PublicTitle]](8_192, "title.publicFideIdAndName"):
        _.expireAfterWrite(1.hour).buildAsyncFuture: id =>
          coll.secondary
            .find(
              bdoc(
                "userId" -> id,
                s"$statusField.n" -> Status.approved.toString,
                "data.selo".exists(false) // showdrez-play
              ),
              bdoc("data.fideId" -> true, "data.public" -> true, "data.realName" -> true).some
            )
            .sort(sort.desc("createdAt"))
            .one[Bdoc]
            .dmap: docOpt =>
              for
                doc <- docOpt
                data <- doc.child("data")
                if ~data.booleanLike("public")
                realName <- data.getAsOpt[RealName]("realName")
                fideId = data.getAsOpt[FideId]("fideId")
              yield (realName, fideId)

    private def titled(u: LightUser): Boolean = u.title.exists(_.isFederation)

    def get(user: LightUser): Fu[Option[PublicTitle]] = titled(user).so(cache.get(user.id))

    def fideId(user: LightUser): Fu[Option[FideId]] = get(user).dmap(_.flatMap(_._2))

    def realName(user: LightUser): Fu[Option[RealName]] = get(user).dmap(_._1F)

  // showdrez-play: mensagens no idioma de quem pediu
  private def comIdioma(to: UserId)(pm: Translate ?=> String): Funit =
    userApi
      .langOf(to)
      .map: lang =>
        given Translate =
          translator.to(lang.flatMap(l => play.api.i18n.Lang.get(l.value)) | lila.core.i18n.ptBrLang)
        lila.common.Bus.pub(SystemMsg.mustRead(to, pm))

  private def avisaSelo(to: UserId, selo: SeloTreinador, aprovado: Boolean): Funit = comIdioma(to):
    val nome = s"${selo.sigla} (${selo.nomeNaTela})"
    val texto =
      if aprovado then
        tres(
          s"""Seu selo de treinador $nome foi confirmado pela administração do Showdrez Play.
Ele já aparece ao lado do seu nome.
As fotos enviadas foram apagadas.""",
          s"""Your coach badge $nome has been confirmed by the Showdrez Play team.
It already appears next to your name.
The photos you sent have been deleted.""",
          s"""Tu insignia de entrenador $nome fue confirmada por la administración de Showdrez Play.
Ya aparece junto a tu nombre.
Las fotos enviadas fueron borradas."""
        )
      else
        tres(
          s"""Seu pedido do selo de treinador $nome não foi aprovado pela administração do Showdrez Play.
As fotos enviadas foram apagadas.""",
          s"""Your request for the coach badge $nome was not approved by the Showdrez Play team.
The photos you sent have been deleted.""",
          s"""Tu solicitud de la insignia de entrenador $nome no fue aprobada por la administración de Showdrez Play.
Las fotos enviadas fueron borradas."""
        )
    s"""
$texto

$baseUrl/account/coach
"""

  private def sendFeedback(req: TitleRequest, feedback: String): Funit = comIdioma(req.userId):
    val texto =
      if req.deTreinador then
        tres(
          "Seu pedido de selo de treinador foi analisado pela administração do Showdrez Play.",
          "Your coach badge request has been reviewed by the Showdrez Play team.",
          "Tu solicitud de insignia de entrenador fue revisada por la administración de Showdrez Play."
        )
      else
        tres(
          "Seu pedido de título foi analisado pela administração do Showdrez Play.",
          "Your title request has been reviewed by the Showdrez Play team.",
          "Tu solicitud de título fue revisada por la administración de Showdrez Play."
        )
    s"""
$texto
${tres("Este é o retorno:", "Here is the feedback:", "Esta es la respuesta:")}

$feedback

$baseUrl/${if req.deTreinador then "account/coach" else "verify-title"}
"""

  object image:
    private val tags = Set("idDocument", "diploma")

    def get(req: TitleRequest, tag: String): Fu[Option[TitleImageStore.Stored]] =
      if !tags.contains(tag) then fuccess(none)
      else req.focusImage(tag).get.so(imageStore.get)

    def upload(req: TitleRequest, picture: PicfitApi.FilePart, tag: String)(using me: Me): Fu[TitleRequest] =
      if !tags.contains(tag) then fufail(s"Invalid tag $tag")
      else
        for
          id <- imageStore.save(req.id, me.userId, tag, picture)
          _ <- req.focusImage(tag).get.so(imageStore.delete)
          _ <- coll.updateField(bid(req.id), tag, id)
        yield req.focusImage(tag).replace(id.some)

    def delete(req: TitleRequest, tag: String): Fu[TitleRequest] = for
      _ <- req.focusImage(tag).get.so(imageStore.delete)
      _ <- coll.unsetField(bid(req.id), tag)
    yield req.focusImage(tag).replace(none)

    def deleteAll(req: TitleRequest): Fu[TitleRequest] = for
      _ <- imageStore.deleteByRequest(req.id)
      _ <- coll.unsetField(bid(req.id), "idDocument")
      _ <- coll.unsetField(bid(req.id), "diploma")
    yield req.copy(idDocument = none, diploma = none)

  /* showdrez-play: varredura de segurança. Apaga foto de pedido que não existe mais,
   * de pedido já aprovado, recusado ou arquivado, e qualquer foto com mais de 30 dias. */
  private[title] def cleanupOldPics: Funit = for
    pics <- imageStore.listAll
    _ <- pics.sequentiallyVoid: (picId, reqId, at) =>
      coll
        .byId[TitleRequest](TitleRequestId(reqId))
        .flatMap:
          case None => imageStore.delete(lila.core.id.ImageId(picId))
          case Some(req) if req.approved || req.status.is(_.rejected) || req.imported =>
            image.deleteAll(req).void
          case Some(req) if at.isBefore(nowInstant.minusDays(30)) => image.deleteAll(req).void
          case _ => funit
  yield ()
