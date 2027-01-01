package lila.title
package ui

import play.api.data.Form

import lila.core.SeloTreinador
import lila.ui.*
import lila.ui.ScalatagsTemplate.{ *, given }

final class TitleUi(helpers: Helpers)(picfitUrl: lila.memo.PicfitUrl):
  import helpers.{ *, given }

  def index(page: Page, intro: Frag) =
    page.css("bits.page"):
      frag(
        intro,
        br,
        br,
        br,
        div(style := "text-align: center;")(
          a(cls := "button button-fat", href := routes.TitleVerify.form)("Pedir verificação de título")
        )
      )

  def create(page: Page, form: Form[TitleRequest.FormData])(using Context) =
    page:
      frag(
        h1(cls := "box__top")(page.title),
        postForm(cls := "form3", action := routes.TitleVerify.create)(
          dataForm(form),
          form3.action(form3.submit("Continuar"))
        )
      )

  // showdrez-play: selo de treinador, dentro de /account
  def createSelo(page: Frag => Page, form: Form[TitleRequest.FormData])(using Context) =
    page:
      div(cls := "box box-pad")(
        h1(cls := "box__top")("Sou treinador"),
        p(
          "Dá aulas de xadrez? Peça o selo de treinador verificado. Ele aparece ao lado do seu nome, ",
          "separado do título de jogador."
        ),
        ul(cls := "title__selos")(
          SeloTreinador.values.toList.map: s =>
            li(userSeloTag(s), " ", s.nome, (s == SeloTreinador.PROF).option(" verificado pelo Showdrez"))
        ),
        p("Você vai precisar de:"),
        ul(cls := "title__selos")(
          li("uma foto de um documento de identidade (RG, CNH ou passaporte);"),
          li(
            "uma comprovação: link do seu perfil na FIDE, link da escola ou do clube, ou foto do certificado."
          )
        ),
        p("As fotos são apagadas assim que o pedido é aprovado, recusado ou cancelado."),
        postForm(cls := "form3", action := routes.TitleVerify.createSelo)(
          seloForm(form),
          form3.action(form3.submit("Continuar"))
        )
      )

  private def seloForm(form: Form[TitleRequest.FormData])(using Context) =
    frag(
      form3.globalError(form),
      form3.split(
        form3.group(form("selo"), "Selo", half = true): field =>
          form3.select(
            field,
            SeloTreinador.values.toList.map(s => s.sigla -> s"${s.sigla} — ${s.nome}"),
            default = "Escolha o seu selo".some
          ),
        form3.group(form("realName"), "Nome completo (como no documento)", half = true)(form3.input(_))
      ),
      form3.split(
        form3.group(
          form("fideId"),
          "Link do seu perfil na FIDE ou ID FIDE",
          help = frag("Para FST, FT, FI, NI e DI.").some,
          half = true
        )(form3.input(_)),
        form3.group(
          form("federationUrl"),
          "Link da escola, do clube ou do certificado",
          help = frag("Se tiver. Sem nenhum link, envie a foto do certificado na próxima tela.").some,
          half = true
        )(form3.input(_))
      ),
      form3.group(
        form("comment"),
        "Comentário",
        help = frag("Opcional: onde dá aulas, há quanto tempo, informações para a análise.").some
      )(form3.textarea(_)(rows := 4))
    )

  // botão "Remover selo": para a própria pessoa e para quem aprova pedidos
  def removerSelo(req: TitleRequest)(using Context) =
    postForm(action := routes.TitleVerify.removerSelo(req.id))(
      form3.submit("Remover o selo", icon = Icon.Trash.some)(
        cls := "button-red button-empty yes-no-confirm"
      )
    )

  def edit(page: Page, form: Form[TitleRequest.FormData], req: TitleRequest)(using Context) =
    page
      .js(esmInitBit("titleRequest")):
        frag(
          h1(cls := "box__top")(page.title),
          standardFlash,
          showStatus(req),
          if req.deTreinador && (req.approved || req.status.is(_.removed))
          then
            frag(
              p(a(href := routes.TitleVerify.novoSelo)("Fazer um novo pedido de selo")),
              req.approved.option(removerSelo(req))
            )
          else if req.status.is(_.approved)
          then a(href := routes.TitleVerify.form)("Fazer um novo pedido de título")
          else if req.status.is(_.rejected)
          then emptyFrag
          else showForms(req, form, inert = req.imported)
        )

  private def showForms(req: TitleRequest, form: Form[TitleRequest.FormData], inert: Boolean)(using Context) =
    div(
      div(cls := "title__images")(
        // showdrez-play: documento + diploma (sem selfie), em português
        imageByTag(
          req,
          "idDocument",
          name = "Documento de identidade (obrigatório)",
          help = div(
            p(
              s"RG, CNH ou passaporte, com o mesmo nome do ${if req.deTreinador then "pedido" else "título"}."
            ),
            p(s"Tamanho máximo: ${lila.memo.PicfitApi.uploadMaxMb} MB."),
            p("A foto é apagada assim que o pedido for aprovado ou recusado.")
          )
        ),
        imageByTag(
          req,
          "diploma",
          name = if req.deTreinador then "Certificado de treinador" else "Diploma do título",
          help = div(
            p(
              if req.deTreinador then "Opcional se você informou o link da FIDE, da escola ou do clube."
              else "Opcional se você informou o ID FIDE ou o link do seu perfil na CBX ou em outra federação."
            ),
            p("Também é apagado depois da análise.")
          )
        )
      ),
      postForm(cls := "form3", action := routes.TitleVerify.update(req.id))(
        if req.deTreinador then seloForm(form) else dataForm(form),
        inert.not.option:
          form3.action(form3.submit("Salvar e enviar para análise"))
      ),
      postForm(cls := "form3", action := routes.TitleVerify.cancel(req.id))(
        form3.action(
          form3.submit("Cancelar o pedido e apagar os dados e as fotos", icon = Icon.Trash.some)(
            cls := "button-red button-empty yes-no-confirm"
          )
        )(cls := "title__cancel")
      )
    )(inert.option(inertAttr))

  private def showStatus(req: TitleRequest) =
    import TitleRequest.Status
    div(cls := "title__status-full")(
      statusFlair(req),
      div(cls := "title__status__body")(
        req.status match
          case Status.building =>
            if req.deTreinador then
              frag(
                "Envie a foto do documento de identidade e uma comprovação: link da FIDE, da escola ou do clube, ou foto do certificado. Depois, clique em Salvar e enviar para análise."
              )
            else
              frag(
                "Envie a foto do documento de identidade e uma comprovação do título: ID FIDE, link da CBX ou da federação, ou foto do diploma."
              )
          case Status.pending(_) =>
            frag(
              h2("Pronto! Seu pedido está na fila."),
              "A administração do Showdrez Play vai analisar o pedido. Você recebe uma mensagem no site quando ele for processado."
            )
          case Status.approved =>
            req.data.selo match
              case Some(s) =>
                h2("Seu selo de treinador ", nbsp, userSeloTag(s), nbsp, s" (${s.nome}) foi confirmado!")
              case None => h2("Seu título ", nbsp, req.data.title.map(userTitleTag), nbsp, " foi confirmado!")
          case Status.removed => h2("Seu selo de treinador foi removido.")
          case Status.rejected => h2("Seu pedido foi recusado.")
          case Status.imported => h2("Seu pedido foi arquivado.")
          case Status.feedback(t) => frag("Retorno da administração:", br, br, strong(t))
      )
    )

  def statusFlair(req: TitleRequest) = iconFlair:
    Flair:
      req.status.name match
        case "approved" => "activity.sparkles"
        case "rejected" => "symbols.cross-mark"
        case "feedback" => "symbols.speech-balloon"
        case "imported" => "objects.books"
        case _ => "objects.hourglass-not-done"

  private def dataForm(form: Form[TitleRequest.FormData])(using Context) =
    frag(
      form3.globalError(form),
      form3.split(
        form3.group(
          form("title"),
          "Título"
        ): field =>
          form3.select(
            field,
            availableTitles.map(t => t -> s"${lila.core.TituloBr.sigla(t)} — ${lila.core.TituloBr.nome(t)}"),
            default = "Escolha o seu título".some
          ),
        form3.group(
          form("realName"),
          "Nome completo (como no documento)",
          half = true
        )(form3.input(_)(autofocus))
      ),
      form3.split(
        form3.group(
          form("fideId"),
          "ID FIDE ou link do perfil na FIDE",
          help = frag("Se tiver.").some,
          half = true
        )(form3.input(_)),
        form3.group(
          form("federationUrl"),
          "Link do seu perfil na CBX ou em outra federação",
          help = frag("Se tiver. Sem ID FIDE nem link, envie a foto do diploma.").some,
          half = true
        )(form3.input(_))
      ),
      // showdrez-play: sem a opção de perfil de treinador
      form3.checkboxGroup(
        form("public"),
        frag("Mostrar meu nome real no perfil"),
        help = frag("Opcional. Sem marcar, só o título aparece; o nome fica guardado apenas no pedido.").some,
        half = true
      ),
      form3.group(
        form("comment"),
        "Comentário",
        help = frag("Opcional: informações extras para a análise.").some,
        half = true
      )(form3.textarea(_)(rows := 4))
    )

  private def imageByTag(t: TitleRequest, tag: String, name: Frag, help: Frag) =
    val image = t.focusImage(tag).get
    div(cls := "title-image-edit", data("post-url") := routes.TitleVerify.image(t.id, tag))(
      h2(name),
      thumbnail(image.map(_ => thumbnail.url(t, tag)), 200)(
        cls := List("drop-target" -> true, "user-image" -> image.isDefined),
        attr("draggable") := "true"
      ),
      help
    )

  // showdrez-play: a imagem vem da rota protegida do lila (MongoDB), não do picfit
  object thumbnail:
    def apply(imageUrl: Option[String], height: Int): Tag =
      imageUrl.fold(fallback): u =>
        img(cls := "title-image", src := u, style := s"max-height: ${height}px")
    def fallback = iconTag(Icon.UploadCloud)(cls := "title-image--fallback")
    def url(req: TitleRequest, tag: String): String = routes.TitleVerify.imageShow(req.id, tag).url
