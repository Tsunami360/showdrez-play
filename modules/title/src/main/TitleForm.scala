package lila.title

import play.api.data.*
import play.api.data.Forms.*

import lila.common.Form.{ cleanNonEmptyText, fideId, into, playerTitle, stringIn, url }
import lila.core.SeloTreinador
import lila.core.user.RealName

object TitleForm:

  // showdrez-play: selo de treinador ("Sou treinador" nas configurações da conta)
  val createSelo = Form:
    mapping(
      "realName" -> cleanNonEmptyText(minLength = 3, maxLength = 120).into[RealName],
      "selo" -> stringIn(SeloTreinador.porSigla.keySet)
        .transform[SeloTreinador](SeloTreinador.porSigla.apply, _.sigla),
      "fideId" -> optional(fideId.field),
      "federationUrl" -> optional(url.field),
      "comment" -> optional(cleanNonEmptyText(maxLength = 2000))
    )((nome, selo, fide, link, comment) =>
      TitleRequest.FormData(nome, none, fide, link, public = false, coach = false, comment, selo.some)
    )(d => d.selo.map(s => (d.realName, s, d.fideId, d.federationUrl, d.comment)))

  val create = Form:
    mapping(
      "realName" -> cleanNonEmptyText(minLength = 3, maxLength = 120).into[RealName],
      "title" -> playerTitle.field.transform[Option[chess.PlayerTitle]](_.some, _ | chess.PlayerTitle.NM),
      "fideId" -> optional(fideId.field),
      "federationUrl" -> optional(url.field),
      "public" -> boolean,
      "coach" -> boolean,
      "comment" -> optional(cleanNonEmptyText(maxLength = 2000))
    )((nome, title, fide, link, public, coach, comment) =>
      TitleRequest.FormData(nome, title, fide, link, public, coach, comment)
    )(d => (d.realName, d.title, d.fideId, d.federationUrl, d.public, d.coach, d.comment).some)
      // showdrez-play: o ID FIDE ou o link da federação podem ser trocados pela foto do diploma,
      // conferida no pedido (TitleRequest.isComplete)
      .verifying(
        "O perfil de treinador exige título público.",
        d => !d.coach || d.public
      )

  def of(req: TitleRequest) = if req.deTreinador then createSelo else create

  def edit(req: TitleRequest) = of(req).fill(req.data)

  val process = Form:
    mapping(
      "text" -> optional(nonEmptyText(maxLength = 2000)),
      "action" -> stringIn(Set("approve", "reject", "feedback"))
    )(ProcessData.apply)(unapply)

  case class ProcessData(text: Option[String], action: String):
    def status =
      import TitleRequest.Status
      action match
        case "approve" => Status.approved
        case "reject" => Status.rejected
        case _ => Status.feedback(text | "?")
