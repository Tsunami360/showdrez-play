package views.showdrez

// showdrez-play: views do selo "CNE verificada", da faixa da CNE na página inicial e da faixa do organizador.

import lila.app.UiEnv.{ *, given }
import lila.app.showdrez.CneSelo

private val chessIdUrl = "https://chessid.com.br"

// ---- página inicial ----
// Cartão da CNE (formato do protótipo aprovado). Começa escondido (classe none): o lobby só mostra se a
// pessoa não fechou antes (localStorage). A miniatura é a arte da edição 2027 do Chess ID ("02 · Ametista",
// 720x454 e 360x227); ao trocar de edição, troque a arte e o ano juntos.
// Textos conferidos em chessid.com.br (31/12/2026): gratuita, digital com QR, pronta em 2 minutos.
private val edicaoDaArte = 2027
def cneBanner(using Translate) =
  val img1x = staticAssetPath("images/showdrez/cne-2027-ametista-360.png")
  val img2x = staticAssetPath("images/showdrez/cne-2027-ametista-720.png")
  div(cls := "lobby__cne none")(
    img(
      cls := "lobby__cne__miniatura",
      src := img1x,
      attr("srcset") := s"$img1x 1x, $img2x 2x",
      widthA := "240",
      heightA := "151",
      alt := tres(
        s"CNE $edicaoDaArte – Carteira Nacional do Enxadrista",
        s"CNE $edicaoDaArte – Brazilian National Chess Player Card",
        s"CNE $edicaoDaArte – Carné Nacional del Ajedrecista (Brasil)"
      )
    ),
    div(cls := "lobby__cne__texto")(
      span(cls := "lobby__cne__edicao")(
        tres(s"EDIÇÃO $edicaoDaArte", s"$edicaoDaArte EDITION", s"EDICIÓN $edicaoDaArte")
      ),
      h2(cls := "lobby__cne__titulo")(
        tres(
          "Tenha sua Carteira Nacional do Enxadrista",
          "Get your Brazilian National Chess Player Card (CNE)",
          "Consigue tu Carné Nacional del Ajedrecista de Brasil (CNE)"
        )
      ),
      p(cls := "lobby__cne__frase")(
        tres(
          "Gratuita e digital, com QR code de verificação, sua categoria, seu clube e seus ratings online. Fica pronta em 2 minutos.",
          "Free and digital, with a verification QR code, your category, your club and your online ratings. Ready in 2 minutes.",
          "Gratuito y digital, con código QR de verificación, tu categoría, tu club y tus ratings en línea. Listo en 2 minutos."
        )
      )
    ),
    a(cls := "lobby__cne__botao", href := chessIdUrl, targetBlank)(
      tres("Fazer minha CNE", "Get my CNE", "Hacer mi CNE")
    ),
    button(
      cls := "lobby__cne__fechar",
      tpe := "button",
      title := tres("Fechar", "Close", "Cerrar"),
      aria.label := tres("Fechar", "Close", "Cerrar")
    )("×")
  )

// ---- perfil público ----
def seloPerfil(u: UserId)(using Translate): Option[Frag] =
  env.showdrezCne
    .seloVigente(u)
    .map: s =>
      a(
        cls := "showdrez-cne-selo",
        href := s.link(env.showdrezCne.api),
        targetBlank,
        title := tres(
          "Carteira Nacional do Enxadrista verificada no Chess ID",
          "Brazilian National Chess Player Card verified on Chess ID",
          "Carné Nacional del Ajedrecista de Brasil verificado en Chess ID"
        )
      )(tres(s"CNE verificada · ${s.edicao}", s"Verified CNE · ${s.edicao}", s"CNE verificada · ${s.edicao}"))

// ---- conta: /account/cne ----
def cnePage(selo: Option[CneSelo], api: String, erro: Option[String])(using Context) =
  views.account.ui.AccountPage(tres("Verificar minha CNE", "Verify my CNE", "Verificar mi CNE"), "cne"):
    div(cls := "box box-pad showdrez-cne")(
      h1(cls := "box__top")(tres("Verificar minha CNE", "Verify my CNE", "Verificar mi CNE")),
      standardFlash,
      erro.map(e => flashMessage("failure")(Avisos(e))),
      selo match
        case Some(s) =>
          div(cls := "showdrez-cne__atual")(
            p(
              if s.vigente then
                frag(
                  tres(
                    "Seu perfil mostra o selo ",
                    "Your profile shows the badge ",
                    "Tu perfil muestra la insignia "
                  ),
                  a(cls := "showdrez-cne-selo", href := s.link(api), targetBlank)(
                    tres(
                      s"CNE verificada · ${s.edicao}",
                      s"Verified CNE · ${s.edicao}",
                      s"CNE verificada · ${s.edicao}"
                    )
                  ),
                  "."
                )
              else
                frag(
                  tres(
                    s"O Chess ID não confirma mais a edição ${s.edicao} da sua CNE (edição anterior), e o selo saiu do perfil. ",
                    s"Chess ID no longer confirms the ${s.edicao} edition of your CNE (previous edition), so the badge was removed from your profile. ",
                    s"Chess ID ya no confirma la edición ${s.edicao} de tu CNE (edición anterior) y la insignia salió del perfil. "
                  ),
                  tres(
                    "Verifique a carteirinha nova para ele voltar.",
                    "Verify your new card to bring it back.",
                    "Verifica el carné nuevo para que vuelva."
                  )
                )
            ),
            p(cls := "muted")(
              tres(
                s"Registro ${s.registro}, verificado em ${showDate(s.verificadoEm)}.",
                s"Registration ${s.registro}, verified on ${showDate(s.verificadoEm)}.",
                s"Registro ${s.registro}, verificado el ${showDate(s.verificadoEm)}."
              )
            ),
            postForm(action := routes.ShowdrezCne.remover)(
              button(cls := "button button-empty button-red", tpe := "submit")(
                tres("Remover selo", "Remove badge", "Quitar insignia")
              )
            )
          )
        case None => emptyFrag
      ,
      p(
        tres("A ", "The ", "El "),
        strong(
          tres(
            "Carteira Nacional do Enxadrista",
            "Brazilian National Chess Player Card",
            "Carné Nacional del Ajedrecista de Brasil"
          )
        ),
        tres(" (CNE) é emitida pelo ", " (CNE) is issued by ", " (CNE) lo emite "),
        a(href := chessIdUrl, targetBlank)("Chess ID Brasil"),
        tres(
          ". Com ela verificada, seu perfil mostra o selo “CNE verificada” com o ano da edição.",
          ". Once verified, your profile shows the “Verified CNE” badge with the edition year.",
          ". Una vez verificado, tu perfil muestra la insignia “CNE verificada” con el año de la edición."
        )
      ),
      postForm(cls := "form3", action := routes.ShowdrezCne.verificar)(
        div(cls := "form-group")(
          label(cls := "form-label", `for` := "cne-link")(
            tres("Link do QR code da carteirinha", "Card QR code link", "Enlace del código QR del carné")
          ),
          input(
            cls := "form-control",
            id := "cne-link",
            name := "link",
            required,
            autocomplete := "off",
            placeholder := "https://chessid.com.br/v/BR-000000-0?ed=2027&t=…"
          ),
          small(cls := "form-help")(
            tres(
              "Leia o QR code da carteirinha com a câmera do celular e cole aqui o endereço que abrir. ",
              "Scan the card's QR code with your phone camera and paste here the address that opens. ",
              "Lee el código QR del carné con la cámara del celular y pega aquí la dirección que se abra. "
            ),
            tres(
              "Só o número não basta: o link do QR tem um código de segurança que prova que a carteirinha é sua.",
              "The number alone is not enough: the QR link has a security code that proves the card is yours.",
              "El número solo no basta: el enlace del QR tiene un código de seguridad que prueba que el carné es tuyo."
            )
          )
        ),
        form3.action(form3.submit(if selo.isDefined then
          tres("Verificar de novo", "Verify again", "Verificar de nuevo")
        else tres("Verificar", "Verify", "Verificar")))
      ),
      div(cls := "showdrez-cne__privacidade")(
        p(
          tres(
            "O Showdrez Play consulta o Chess ID pelo servidor e guarda só o número do registro, o ano da edição e a data da verificação. ",
            "Showdrez Play checks with Chess ID from the server and stores only the registration number, the edition year and the verification date. ",
            "Showdrez Play consulta a Chess ID desde el servidor y guarda solo el número de registro, el año de la edición y la fecha de verificación. "
          ),
          tres(
            "Seu nome, estado e federação não são guardados nem aparecem no seu perfil. ",
            "Your name, state and federation are not stored and don't appear on your profile. ",
            "Tu nombre, estado y federación no se guardan ni aparecen en tu perfil. "
          ),
          tres(
            "Cada CNE só pode ficar em uma conta. Você pode remover o selo quando quiser.",
            "Each CNE can be linked to a single account. You can remove the badge at any time.",
            "Cada CNE solo puede estar en una cuenta. Puedes quitar la insignia cuando quieras."
          )
        )
      )
    )

// ---- faixa do organizador (só com showdrez.organizador.enabled = true) ----
def organizadorFaixa(chave: String, criador: UserId)(using ctx: Context): Frag =
  val cne = env.showdrezCne
  if !cne.organizadorLigado then emptyFrag
  else
    val (tipo, id) = chave.span(_ != ':') match
      case (t, i) => (t, i.drop(1))
    frag(
      cne
        .organizador(chave)
        .map: o =>
          val conteudo = frag(
            o.logo.map(l => img(cls := "showdrez-org__logo", src := l, alt := "")),
            div(cls := "showdrez-org__nome")(
              small(tres("Organização", "Organizer", "Organización")),
              strong(o.nome)
            )
          )
          o.link match
            case Some(l) =>
              a(cls := "showdrez-org", href := l, targetBlank, rel := "nofollow noopener")(conteudo)
            case None => div(cls := "showdrez-org")(conteudo)
      ,
      ctx
        .is(criador)
        .option(
          a(cls := "showdrez-org__editar", href := routes.ShowdrezCne.organizador(tipo, id))(
            tres("Faixa do organizador", "Organizer banner", "Banda del organizador")
          )
        )
    )

def organizadorPage(
    tipo: String,
    id: String,
    atual: Option[lila.app.showdrez.ShowdrezCne.Organizador],
    volta: String
)(using
    Context
) =
  Page(tres("Faixa do organizador", "Organizer banner", "Banda del organizador")):
    main(cls := "page-small box box-pad")(
      h1(cls := "box__top")(tres("Faixa do organizador", "Organizer banner", "Banda del organizador")),
      standardFlash,
      p(
        tres(
          "Aparece no topo da lateral do torneio. Deixe o nome vazio para tirar a faixa.",
          "Shown at the top of the tournament sidebar. Leave the name empty to remove the banner.",
          "Aparece en la parte superior de la barra lateral del torneo. Deja el nombre vacío para quitar la banda."
        )
      ),
      postForm(cls := "form3", action := routes.ShowdrezCne.organizadorGravar(tipo, id))(
        campo(
          "nome",
          tres("Nome do organizador", "Organizer name", "Nombre del organizador"),
          atual.so(_.nome),
          "Clube de Xadrez Exemplo"
        ),
        campo(
          "logo",
          tres(
            "Logo (endereço https da imagem, opcional)",
            "Logo (https address of the image, optional)",
            "Logo (dirección https de la imagen, opcional)"
          ),
          atual.flatMap(_.logo).orZero,
          "https://…"
        ),
        campo(
          "link",
          tres("Link (https, opcional)", "Link (https, optional)", "Enlace (https, opcional)"),
          atual.flatMap(_.link).orZero,
          "https://…"
        ),
        form3.action(
          frag(
            a(href := volta)(tres("Voltar", "Back", "Volver")),
            form3.submit(tres("Salvar", "Save", "Guardar"))
          )
        )
      )
    )

private def campo(nome: String, rotulo: String, valor: String, exemplo: String) =
  div(cls := "form-group")(
    label(cls := "form-label", `for` := s"org-$nome")(rotulo),
    input(cls := "form-control", id := s"org-$nome", name := nome, value := valor, placeholder := exemplo)
  )
