package lila.title
package ui

import play.api.data.Form

import lila.core.SeloTreinador
import lila.ui.*
import lila.ui.ScalatagsTemplate.{ *, given }

final class TitleUi(helpers: Helpers)(picfitUrl: lila.memo.PicfitUrl):
  import helpers.{ *, given }

  def index(page: Page, intro: Frag)(using Translate) =
    page.css("bits.page"):
      frag(
        intro,
        br,
        br,
        br,
        div(style := "text-align: center;")(
          a(cls := "button button-fat", href := routes.TitleVerify.form)(
            tres("Pedir verificação de título", "Request title verification", "Pedir verificación de título")
          )
        )
      )

  def create(page: Page, form: Form[TitleRequest.FormData])(using Context) =
    page:
      frag(
        h1(cls := "box__top")(page.title),
        postForm(cls := "form3", action := routes.TitleVerify.create)(
          dataForm(form),
          form3.action(form3.submit(tres("Continuar", "Continue", "Continuar")))
        )
      )

  // showdrez-play: selo de treinador, dentro de /account
  def createSelo(page: Frag => Page, form: Form[TitleRequest.FormData])(using Context) =
    page:
      div(cls := "box box-pad")(
        h1(cls := "box__top")(tres("Sou treinador", "I am a coach", "Soy entrenador")),
        p(
          tres(
            "Dá aulas de xadrez? Peça o selo de treinador verificado. Ele aparece ao lado do seu nome, ",
            "Do you teach chess? Request the verified coach badge. It appears next to your name, ",
            "¿Das clases de ajedrez? Pide la insignia de entrenador verificado. Aparece junto a tu nombre, "
          ),
          tres(
            "separado do título de jogador.",
            "separate from your player title.",
            "separada del título de jugador."
          )
        ),
        ul(cls := "title__selos")(
          SeloTreinador.values.toList.map: s =>
            li(
              userSeloTag(s),
              s" ${s.nomeNaTela} (${s.sigla})",
              (s == SeloTreinador.PROF).option(
                tres(" verificado pelo Showdrez", " verified by Showdrez", " verificado por Showdrez")
              )
            )
        ),
        p(tres("Você vai precisar de:", "You will need:", "Vas a necesitar:")),
        ul(cls := "title__selos")(
          li(
            tres(
              "uma foto de um documento de identidade (RG, CNH ou passaporte);",
              "a photo of an identity document (ID card, driver's license or passport);",
              "una foto de un documento de identidad (DNI, licencia de conducir o pasaporte);"
            )
          ),
          li(
            tres(
              "uma comprovação: link do seu perfil na FIDE, link da escola ou do clube, ou foto do certificado.",
              "a proof: link to your FIDE profile, link to your school or club, or a photo of the certificate.",
              "una prueba: enlace a tu perfil de la FIDE, enlace de la escuela o del club, o foto del certificado."
            )
          )
        ),
        p(
          tres(
            "As fotos são apagadas assim que o pedido é aprovado, recusado ou cancelado.",
            "Photos are deleted as soon as the request is approved, declined or cancelled.",
            "Las fotos se borran en cuanto la solicitud se aprueba, se rechaza o se cancela."
          )
        ),
        postForm(cls := "form3", action := routes.TitleVerify.createSelo)(
          seloForm(form),
          form3.action(form3.submit(tres("Continuar", "Continue", "Continuar")))
        )
      )

  private def seloForm(form: Form[TitleRequest.FormData])(using Context) =
    frag(
      form3.globalError(form),
      form3.split(
        form3.group(form("selo"), tres("Selo", "Badge", "Insignia"), half = true): field =>
          form3.select(
            field,
            SeloTreinador.values.toList.map(s => s.sigla -> s"${s.sigla} — ${s.nomeNaTela}"),
            default = tres("Escolha o seu selo", "Choose your badge", "Elige tu insignia").some
          ),
        form3.group(
          form("realName"),
          tres(
            "Nome completo (como no documento)",
            "Full name (as in the document)",
            "Nombre completo (como en el documento)"
          ),
          half = true
        )(form3.input(_))
      ),
      form3.split(
        form3.group(
          form("fideId"),
          tres(
            "Link do seu perfil na FIDE ou ID FIDE",
            "Link to your FIDE profile, or FIDE ID",
            "Enlace de tu perfil de la FIDE o ID FIDE"
          ),
          help = frag(
            tres("Para FST, FT, FI, NI e DI.", "For FST, FT, FI, NI and DI.", "Para FST, FT, FI, NI y DI.")
          ).some,
          half = true
        )(form3.input(_)),
        form3.group(
          form("federationUrl"),
          tres(
            "Link da escola, do clube ou do certificado",
            "Link to the school, club or certificate",
            "Enlace de la escuela, del club o del certificado"
          ),
          help = frag(
            tres(
              "Se tiver. Sem nenhum link, envie a foto do certificado na próxima tela.",
              "If you have one. Without any link, send a photo of the certificate on the next screen.",
              "Si tienes. Sin ningún enlace, envía la foto del certificado en la siguiente pantalla."
            )
          ).some,
          half = true
        )(form3.input(_))
      ),
      form3.group(
        form("comment"),
        tres("Comentário", "Comment", "Comentario"),
        help = frag(
          tres(
            "Opcional: onde dá aulas, há quanto tempo, informações para a análise.",
            "Optional: where you teach, for how long, information for the review.",
            "Opcional: dónde das clases, desde cuándo, información para la revisión."
          )
        ).some
      )(form3.textarea(_)(rows := 4))
    )

  // botão "Remover selo": para a própria pessoa e para quem aprova pedidos
  def removerSelo(req: TitleRequest)(using Context) =
    postForm(action := routes.TitleVerify.removerSelo(req.id))(
      form3.submit(tres("Remover o selo", "Remove the badge", "Quitar la insignia"), icon = Icon.Trash.some)(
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
              p(
                a(href := routes.TitleVerify.novoSelo)(
                  tres(
                    "Fazer um novo pedido de selo",
                    "Make a new badge request",
                    "Hacer una nueva solicitud de insignia"
                  )
                )
              ),
              req.approved.option(removerSelo(req))
            )
          else if req.status.is(_.approved)
          then
            a(href := routes.TitleVerify.form)(
              tres(
                "Fazer um novo pedido de título",
                "Make a new title request",
                "Hacer una nueva solicitud de título"
              )
            )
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
          name = tres(
            "Documento de identidade (obrigatório)",
            "Identity document (required)",
            "Documento de identidad (obligatorio)"
          ),
          help = div(
            p(
              if req.deTreinador then
                tres(
                  "RG, CNH ou passaporte, com o mesmo nome do pedido.",
                  "ID card, driver's license or passport, with the same name as the request.",
                  "DNI, licencia de conducir o pasaporte, con el mismo nombre de la solicitud."
                )
              else
                tres(
                  "RG, CNH ou passaporte, com o mesmo nome do título.",
                  "ID card, driver's license or passport, with the same name as the title.",
                  "DNI, licencia de conducir o pasaporte, con el mismo nombre del título."
                )
            ),
            p(
              tres(
                s"Tamanho máximo: ${lila.memo.PicfitApi.uploadMaxMb} MB.",
                s"Maximum size: ${lila.memo.PicfitApi.uploadMaxMb} MB.",
                s"Tamaño máximo: ${lila.memo.PicfitApi.uploadMaxMb} MB."
              )
            ),
            p(
              tres(
                "A foto é apagada assim que o pedido for aprovado ou recusado.",
                "The photo is deleted as soon as the request is approved or declined.",
                "La foto se borra en cuanto la solicitud se aprueba o se rechaza."
              )
            )
          )
        ),
        imageByTag(
          req,
          "diploma",
          name = if req.deTreinador then
            tres("Certificado de treinador", "Coach certificate", "Certificado de entrenador")
          else tres("Diploma do título", "Title diploma", "Diploma del título"),
          help = div(
            p(
              if req.deTreinador then
                tres(
                  "Opcional se você informou o link da FIDE, da escola ou do clube.",
                  "Optional if you provided a FIDE, school or club link.",
                  "Opcional si indicaste el enlace de la FIDE, de la escuela o del club."
                )
              else
                tres(
                  "Opcional se você informou o ID FIDE ou o link do seu perfil na CBX ou em outra federação.",
                  "Optional if you provided your FIDE ID or a link to your profile on your federation's website.",
                  "Opcional si indicaste tu ID FIDE o el enlace de tu perfil en tu federación."
                )
            ),
            p(
              tres(
                "Também é apagado depois da análise.",
                "Also deleted after the review.",
                "También se borra después de la revisión."
              )
            )
          )
        )
      ),
      postForm(cls := "form3", action := routes.TitleVerify.update(req.id))(
        if req.deTreinador then seloForm(form) else dataForm(form),
        inert.not.option:
          form3.action(
            form3.submit(
              tres("Salvar e enviar para análise", "Save and send for review", "Guardar y enviar a revisión")
            )
          )
      ),
      postForm(cls := "form3", action := routes.TitleVerify.cancel(req.id))(
        form3.action(
          form3.submit(
            tres(
              "Cancelar o pedido e apagar os dados e as fotos",
              "Cancel the request and delete the data and photos",
              "Cancelar la solicitud y borrar los datos y las fotos"
            ),
            icon = Icon.Trash.some
          )(
            cls := "button-red button-empty yes-no-confirm"
          )
        )(cls := "title__cancel")
      )
    )(inert.option(inertAttr))

  private def showStatus(req: TitleRequest)(using Translate) =
    import TitleRequest.Status
    div(cls := "title__status-full")(
      statusFlair(req),
      div(cls := "title__status__body")(
        req.status match
          case Status.building =>
            if req.deTreinador then
              frag(
                tres(
                  "Envie a foto do documento de identidade e uma comprovação: link da FIDE, da escola ou do clube, ou foto do certificado. Depois, clique em Salvar e enviar para análise.",
                  "Send the photo of your identity document and a proof: FIDE, school or club link, or a photo of the certificate. Then click Save and send for review.",
                  "Envía la foto del documento de identidad y una prueba: enlace de la FIDE, de la escuela o del club, o foto del certificado. Después, haz clic en Guardar y enviar a revisión."
                )
              )
            else
              frag(
                tres(
                  "Envie a foto do documento de identidade e uma comprovação do título: ID FIDE, link da CBX ou da federação, ou foto do diploma.",
                  "Send the photo of your identity document and a proof of your title: FIDE ID, federation link, or a photo of the diploma.",
                  "Envía la foto del documento de identidad y una prueba del título: ID FIDE, enlace de la federación o foto del diploma."
                )
              )
          case Status.pending(_) =>
            frag(
              h2(
                tres(
                  "Pronto! Seu pedido está na fila.",
                  "Done! Your request is in the queue.",
                  "¡Listo! Tu solicitud está en la cola."
                )
              ),
              tres(
                "A administração do Showdrez Play vai analisar o pedido. Você recebe uma mensagem no site quando ele for processado.",
                "The Showdrez Play team will review your request. You will get a message on the site once it is processed.",
                "La administración de Showdrez Play revisará la solicitud. Recibirás un mensaje en el sitio cuando se procese."
              )
            )
          case Status.approved =>
            req.data.selo match
              case Some(s) =>
                h2(
                  tres("Seu selo de treinador ", "Your coach badge ", "Tu insignia de entrenador "),
                  nbsp,
                  userSeloTag(s),
                  nbsp,
                  tres(
                    s" (${s.nomeNaTela}) foi confirmado!",
                    s" (${s.nomeNaTela}) has been confirmed!",
                    s" (${s.nomeNaTela}) fue confirmada!"
                  )
                )
              case None =>
                h2(
                  tres("Seu título ", "Your title ", "Tu título "),
                  nbsp,
                  req.data.title.map(userTitleTag),
                  nbsp,
                  tres(" foi confirmado!", " has been confirmed!", " fue confirmado!")
                )
          case Status.removed =>
            h2(
              tres(
                "Seu selo de treinador foi removido.",
                "Your coach badge has been removed.",
                "Tu insignia de entrenador fue quitada."
              )
            )
          case Status.rejected =>
            h2(tres("Seu pedido foi recusado.", "Your request was declined.", "Tu solicitud fue rechazada."))
          case Status.imported =>
            h2(tres("Seu pedido foi arquivado.", "Your request was archived.", "Tu solicitud fue archivada."))
          case Status.feedback(t) =>
            frag(
              tres("Retorno da administração:", "Feedback from the team:", "Respuesta de la administración:"),
              br,
              br,
              strong(t)
            )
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
          tres("Título", "Title", "Título")
        ): field =>
          form3.select(
            field,
            availableTitles.map(t => t -> s"${lila.core.TituloBr.sigla(t)} — ${SeloNaTela.nomeDoTitulo(t)}"),
            default = tres("Escolha o seu título", "Choose your title", "Elige tu título").some
          ),
        form3.group(
          form("realName"),
          tres(
            "Nome completo (como no documento)",
            "Full name (as in the document)",
            "Nombre completo (como en el documento)"
          ),
          half = true
        )(form3.input(_)(autofocus))
      ),
      form3.split(
        form3.group(
          form("fideId"),
          tres(
            "ID FIDE ou link do perfil na FIDE",
            "FIDE ID or link to your FIDE profile",
            "ID FIDE o enlace del perfil de la FIDE"
          ),
          help = frag(tres("Se tiver.", "If you have one.", "Si tienes.")).some,
          half = true
        )(form3.input(_)),
        form3.group(
          form("federationUrl"),
          tres(
            "Link do seu perfil na CBX ou em outra federação",
            "Link to your profile on your federation's website",
            "Enlace de tu perfil en tu federación"
          ),
          help = frag(
            tres(
              "Se tiver. Sem ID FIDE nem link, envie a foto do diploma.",
              "If you have one. Without a FIDE ID or link, send a photo of the diploma.",
              "Si tienes. Sin ID FIDE ni enlace, envía la foto del diploma."
            )
          ).some,
          half = true
        )(form3.input(_))
      ),
      // showdrez-play: sem a opção de perfil de treinador
      form3.checkboxGroup(
        form("public"),
        frag(
          tres(
            "Mostrar meu nome real no perfil",
            "Show my real name on my profile",
            "Mostrar mi nombre real en el perfil"
          )
        ),
        help = frag(
          tres(
            "Opcional. Sem marcar, só o título aparece; o nome fica guardado apenas no pedido.",
            "Optional. If unchecked, only the title is shown; the name is kept only in the request.",
            "Opcional. Sin marcar, solo aparece el título; el nombre queda guardado solo en la solicitud."
          )
        ).some,
        half = true
      ),
      form3.group(
        form("comment"),
        tres("Comentário", "Comment", "Comentario"),
        help = frag(
          tres(
            "Opcional: informações extras para a análise.",
            "Optional: extra information for the review.",
            "Opcional: información adicional para la revisión."
          )
        ).some,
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
