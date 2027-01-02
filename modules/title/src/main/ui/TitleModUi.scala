package lila.title
package ui

import lila.core.config.NetDomain
import lila.ui.*
import lila.ui.ScalatagsTemplate.{ *, given }

final class TitleModUi(helpers: Helpers)(ui: TitleUi)(using NetDomain):
  import helpers.{ *, given }

  // showdrez-play: o pedido é de título ou de selo de treinador
  private def pedido(r: TitleRequest)(using Translate): Frag =
    r.data.selo.fold[Frag](frag(r.data.title.map(userTitleTag)))(s =>
      frag(userSeloTag(s), s" ${s.nome} (${s.sigla})")
    )

  def queue(reqs: List[TitleRequest], treinadores: List[TitleRequest])(using ctx: Context): Frag =
    frag(
      tabela(reqs),
      treinadores.nonEmpty.option(
        frag(h2(cls := "title-queue__treinadores")("Selos de treinador em vigor"), tabela(treinadores))
      )
    )

  private def tabela(reqs: List[TitleRequest])(using ctx: Context): Frag =
    table(cls := "slist slist-pad see title-queue")(
      thead(tr(th("Conta"), th("Pedido"), th("Data"), th)),
      tbody(
        reqs.map: r =>
          tr(
            td(userIdLink(r.userId.some, params = "?mod")),
            td(pedido(r), " · ", r.data.realName),
            td(momentFromNow(r.history.head.at)),
            td(a(href := routes.TitleVerify.show(r.id), cls := "button button-empty")("Ver"))
          )
      )
    )

  def show(req: TitleRequest, user: User, fide: Option[Frag], similar: List[TitleRequest], modZone: Frag)(
      using Context
  ) =
    def pictureIfGranted(tag: String) =
      req
        .focusImage(tag)
        .get
        .flatMap: _ =>
          val u = ui.thumbnail.url(req, tag)
          Granter.opt(_.TitleRequest).option(a(href := u, targetBlank)(ui.thumbnail(u.some, 500)))
    Page(s"${user.username}'s title verification")
      .css("bits.titleRequest")
      .css(Granter.opt(_.AccountInfo).option("mod.user"))
      .js(esmInitBit("titleRequest") ++ Granter.opt(_.AccountInfo).so(Esm("mod.user"))):
        main(cls := "box box-pad page title-mod")(
          div(cls := "box__top")(
            h1(
              if req.deTreinador then "Selo de treinador de " else "Verificação de título de ",
              userLink(user),
              " ",
              showStatus(req.status)
            ),
            div(cls := "box__top__actions")(
              a(
                cls := "button button-empty mod-zone-toggle",
                href := routes.User.mod(user.id),
                titleOrText("Zona de moderação (atalho: m)"),
                dataIcon := Icon.Agent
              )
            )
          ),
          standardFlash,
          modZone,
          div(cls := "title-mod__history")(
            h2("Histórico"),
            table(cls := "slist")(
              req.history.toList.reverse.map: h =>
                tr(
                  td(momentFromNow(h.at)),
                  td(showStatus(h.status)),
                  td(h.status.textOpt)
                )
            )
          ),
          div(cls := "title-mod__similar")(
            h2("Pedidos parecidos"),
            table(cls := "slist")(
              similar.map: r =>
                tr(
                  td(userIdLink(r.userId.some, params = "?mod")),
                  td(pedido(r), " · ", r.data.realName),
                  td(showStatus(r.status), nbsp, momentFromNow(r.history.head.at)),
                  td(a(href := routes.TitleVerify.show(r.id), cls := "button button-empty")("Ver pedido"))
                )
            )
          ),
          div(cls := "title-mod__data")(
            h2("Pedido"),
            table(cls := "slist")(
              tr(th("Situação"), td(showStatus(req.status))),
              tr(th(if req.deTreinador then "Selo pedido" else "Título pedido"), td(pedido(req))),
              req.deTreinador.not.option(
                tr(th("Nome real público"), td(if req.data.public then goodTag("Sim") else badTag("Não")))
              ),
              // showdrez-play: sem a linha de treinador (opção escondida no formulário)
              tr(th("Nome real"), td(req.data.realName)),
              tr(
                th("Perfil FIDE"),
                td(
                  req.data.fideId match
                    case Some(id) =>
                      fide match
                        case Some(found) => found
                        case None => badTag("ID FIDE inválido: ", strong(id))
                    case None => "Não informado"
                )
              ),
              tr(
                th(if req.deTreinador then "Escola, clube ou certificado" else "CBX ou outra federação"),
                td(req.data.federationUrl match
                  case Some(url) => a(href := url.toString, targetBlank)(url.toString)
                  case None => "Não informado")
              ),
              pictureIfGranted("idDocument").map: idPic =>
                tr(
                  th("Documento de identidade"),
                  td(idPic)
                ),
              pictureIfGranted("diploma").map: diplomaPic =>
                tr(
                  th(if req.deTreinador then "Certificado" else "Diploma"),
                  td(diplomaPic)
                ),
              tr(th("Comentário"), td(req.data.comment.map(richText(_))))
            )
          ),
          (req.deTreinador && req.approved && Granter.opt(_.TitleRequest)).option(ui.removerSelo(req)),
          // showdrez-play: selo aprovado ou retirado não volta para decisão (as fotos já foram apagadas)
          (Granter.opt(_.TitleRequest) && !(req.deTreinador && (req.approved || req.status.is(_.removed))))
            .option(
              div(cls := "title-mod__actions")(
                postForm(action := routes.TitleVerify.process(req.id))(
                  form3
                    .group(
                      lila.title.TitleForm.process("text"),
                      "Pedir alterações"
                    )(form3.textarea(_)(rows := 2, required)),
                  form3.actions(
                    submitButton(
                      cls := "button button-red button-empty button-fat",
                      name := "action",
                      value := "reject",
                      if req.status.is(_.rejected)
                      then disabled := true
                      else attr("formnovalidate").empty
                    )("Recusar pedido"),
                    submitButton(
                      cls := "button button-blue button-fat",
                      name := "action",
                      value := "feedback"
                    )(
                      "Pedir alterações"
                    ),
                    submitButton(
                      cls := "button button-green button-fat",
                      name := "action",
                      value := "approve",
                      attr("formnovalidate").empty
                    )(
                      "Aprovar pedido"
                    )
                  )
                )
              )
            )
        )

  // showdrez-play: situação em português
  private val statusPt = Map(
    "building" -> "em preenchimento",
    "pending" -> "na fila",
    "approved" -> "aprovado",
    "rejected" -> "recusado",
    "feedback" -> "alterações pedidas",
    "imported" -> "arquivado",
    "removed" -> "selo removido"
  )
  private def showStatus(status: TitleRequest.Status) =
    span(cls := s"title__status title__status--${status.name}")(statusPt.getOrElse(status.name, status.name))
