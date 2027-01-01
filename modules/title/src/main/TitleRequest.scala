package lila.title

import chess.{ FideId, PlayerTitle }
import io.mola.galimatias.URL
import monocle.syntax.all.*
import reactivemongo.api.bson.Macros.Annotations.Key
import scalalib.ThreadLocalRandom

import lila.core.SeloTreinador
import lila.core.id.{ ImageId, TitleRequestId }
import lila.core.user.RealName

case class TitleRequest(
    @Key("_id") id: TitleRequestId,
    userId: UserId,
    data: TitleRequest.FormData,
    idDocument: Option[ImageId],
    diploma: Option[ImageId], // showdrez-play: foto do diploma no lugar da selfie
    history: NonEmptyList[TitleRequest.StatusAt], // newest first
    createdAt: Instant
):
  import TitleRequest.*

  def status = history.head.status

  def imported = status.is(_.imported)

  def approved = status == Status.approved

  def deTreinador = data.selo.isDefined // showdrez-play

  def isRejectedButCanTryAgain = status.is(_.rejected) &&
    history.head.at.isBefore(nowInstant.minus(14.days))

  def tryAgain =
    if isRejectedButCanTryAgain then pushStatus(Status.building)
    else this

  def pushStatus(s: TitleRequest.Status): TitleRequest = copy(
    history =
      if status != s then s.now :: history
      else history.copy(head = s.now)
  )

  def update(data: FormData): TitleRequest =
    val novo = copy(data = data)
    novo.pushStatus:
      if !novo.isComplete then Status.building
      else if status.is(_.building) || status.isFeedback then Status.pending(data.comment | "")
      else status

  // showdrez-play: documento obrigatório + (ID FIDE ou link da federação ou foto do diploma)
  def isComplete = idDocument.isDefined &&
    (diploma.isDefined || data.fideId.isDefined || data.federationUrl.isDefined)

  def focusImage(tag: String) =
    if tag == "idDocument" then this.focus(_.idDocument)
    else if tag == "diploma" then this.focus(_.diploma)
    else sys.error(s"Invalid image tag $tag")

object TitleRequest:

  case class FormData(
      realName: RealName,
      title: Option[PlayerTitle], // showdrez-play: vazio nos pedidos de selo de treinador
      fideId: Option[FideId],
      federationUrl: Option[URL],
      public: Boolean,
      coach: Boolean,
      comment: Option[String],
      selo: Option[SeloTreinador] = None // showdrez-play: preenchido só nos pedidos de selo de treinador
  )
  enum Status:
    case building // showdrez-play: até ter o documento e uma comprovação do título
    case pending(val comment: String) // needs moderator review
    case approved
    case feedback(val text: String)
    case rejected
    case imported
    case removed // showdrez-play: selo aprovado e depois retirado
    def name = this match
      case pending(_) => "pending"
      case feedback(_) => "feedback"
      case s => s.toString
    def now: StatusAt = StatusAt(this, nowInstant)
    def is(s: Status.type => Status) = this == s(Status)
    def isPending = name == "pending"
    def isFeedback = name == "feedback"
    def textOpt = this match
      case pending(t) => t.some
      case feedback(t) => t.some
      case _ => none

  case class StatusAt(status: Status, at: Instant)

  def make(userId: UserId, data: FormData): TitleRequest =
    TitleRequest(
      id = TitleRequestId(ThreadLocalRandom.nextString(6)),
      userId = userId,
      data = data,
      idDocument = none,
      diploma = none,
      history = NonEmptyList.one(Status.building.now),
      createdAt = nowInstant
    )
