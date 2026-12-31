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
def cneBanner =
  val img1x = staticAssetPath("images/showdrez/cne-2027-ametista-360.png")
  val img2x = staticAssetPath("images/showdrez/cne-2027-ametista-720.png")
  div(cls := "lobby__cne none")(
    img(
      cls := "lobby__cne__miniatura",
      src := img1x,
      attr("srcset") := s"$img1x 1x, $img2x 2x",
      widthA := "240",
      heightA := "151",
      alt := s"CNE $edicaoDaArte – Carteira Nacional do Enxadrista"
    ),
    div(cls := "lobby__cne__texto")(
      span(cls := "lobby__cne__edicao")(s"EDIÇÃO $edicaoDaArte"),
      h2(cls := "lobby__cne__titulo")("Tenha sua Carteira Nacional do Enxadrista"),
      p(cls := "lobby__cne__frase")(
        "Gratuita e digital, com QR code de verificação, sua categoria, seu clube e seus ratings online. Fica pronta em 2 minutos."
      )
    ),
    a(cls := "lobby__cne__botao", href := chessIdUrl, targetBlank)("Fazer minha CNE"),
    button(cls := "lobby__cne__fechar", tpe := "button", title := "Fechar", aria.label := "Fechar")("×")
  )

// ---- perfil público ----
def seloPerfil(u: UserId): Option[Frag] =
  env.showdrezCne
    .seloVigente(u)
    .map: s =>
      a(
        cls := "showdrez-cne-selo",
        href := s.link(env.showdrezCne.api),
        targetBlank,
        title := "Carteira Nacional do Enxadrista verificada no Chess ID"
      )(s"CNE verificada · ${s.edicao}")

// ---- conta: /account/cne ----
def cnePage(selo: Option[CneSelo], api: String, erro: Option[String])(using Context) =
  views.account.ui.AccountPage("Verificar minha CNE", "cne"):
    div(cls := "box box-pad showdrez-cne")(
      h1(cls := "box__top")("Verificar minha CNE"),
      standardFlash,
      erro.map(e => flashMessage("failure")(e)),
      selo match
        case Some(s) =>
          div(cls := "showdrez-cne__atual")(
            p(
              if s.vigente then
                frag(
                  "Seu perfil mostra o selo ",
                  a(cls := "showdrez-cne-selo", href := s.link(api), targetBlank)(
                    s"CNE verificada · ${s.edicao}"
                  ),
                  "."
                )
              else
                frag(
                  s"O Chess ID não confirma mais a edição ${s.edicao} da sua CNE (edição anterior), e o selo saiu do perfil. ",
                  "Verifique a carteirinha nova para ele voltar."
                )
            ),
            p(cls := "muted")(s"Registro ${s.registro}, verificado em ${showDate(s.verificadoEm)}."),
            postForm(action := routes.ShowdrezCne.remover)(
              button(cls := "button button-empty button-red", tpe := "submit")("Remover selo")
            )
          )
        case None => emptyFrag
      ,
      p(
        "A ",
        strong("Carteira Nacional do Enxadrista"),
        " (CNE) é emitida pelo ",
        a(href := chessIdUrl, targetBlank)("Chess ID Brasil"),
        ". Com ela verificada, seu perfil mostra o selo “CNE verificada” com o ano da edição."
      ),
      postForm(cls := "form3", action := routes.ShowdrezCne.verificar)(
        div(cls := "form-group")(
          label(cls := "form-label", `for` := "cne-link")("Link do QR code da carteirinha"),
          input(
            cls := "form-control",
            id := "cne-link",
            name := "link",
            required,
            autocomplete := "off",
            placeholder := "https://chessid.com.br/v/BR-000000-0?ed=2027&t=…"
          ),
          small(cls := "form-help")(
            "Leia o QR code da carteirinha com a câmera do celular e cole aqui o endereço que abrir. ",
            "Só o número não basta: o link do QR tem um código de segurança que prova que a carteirinha é sua."
          )
        ),
        form3.action(form3.submit(if selo.isDefined then "Verificar de novo" else "Verificar"))
      ),
      div(cls := "showdrez-cne__privacidade")(
        p(
          "O Showdrez Play consulta o Chess ID pelo servidor e guarda só o número do registro, o ano da edição e a data da verificação. ",
          "Seu nome, estado e federação não são guardados nem aparecem no seu perfil. ",
          "Cada CNE só pode ficar em uma conta. Você pode remover o selo quando quiser."
        )
      )
    )

// ---- faixa do organizador (só com showdrez.organizador.enabled = true) ----
def organizadorFaixa(chave: String, criador: UserId)(using ctx: Context): Frag =
  val cne = env.showdrezCne
  if !cne.organizadorLigado then emptyFrag
  else
    val (tipo, id) = chave.span(_ != ':') match { case (t, i) => (t, i.drop(1)) }
    frag(
      cne
        .organizador(chave)
        .map: o =>
          val conteudo = frag(
            o.logo.map(l => img(cls := "showdrez-org__logo", src := l, alt := "")),
            div(cls := "showdrez-org__nome")(small("Organização"), strong(o.nome))
          )
          o.link match
            case Some(l) => a(cls := "showdrez-org", href := l, targetBlank, rel := "nofollow noopener")(conteudo)
            case None => div(cls := "showdrez-org")(conteudo)
      ,
      ctx
        .is(criador)
        .option(
          a(cls := "showdrez-org__editar", href := routes.ShowdrezCne.organizador(tipo, id))(
            "Faixa do organizador"
          )
        )
    )

def organizadorPage(tipo: String, id: String, atual: Option[lila.app.showdrez.ShowdrezCne.Organizador], volta: String)(
    using Context
) =
  Page("Faixa do organizador"):
    main(cls := "page-small box box-pad")(
      h1(cls := "box__top")("Faixa do organizador"),
      standardFlash,
      p("Aparece no topo da lateral do torneio. Deixe o nome vazio para tirar a faixa."),
      postForm(cls := "form3", action := routes.ShowdrezCne.organizadorGravar(tipo, id))(
        campo("nome", "Nome do organizador", atual.so(_.nome), "Clube de Xadrez Exemplo"),
        campo("logo", "Logo (endereço https da imagem, opcional)", atual.flatMap(_.logo).orZero, "https://…"),
        campo("link", "Link (https, opcional)", atual.flatMap(_.link).orZero, "https://…"),
        form3.action(frag(a(href := volta)("Voltar"), form3.submit("Salvar")))
      )
    )

private def campo(nome: String, rotulo: String, valor: String, exemplo: String) =
  div(cls := "form-group")(
    label(cls := "form-label", `for` := s"org-$nome")(rotulo),
    input(cls := "form-control", id := s"org-$nome", name := nome, value := valor, placeholder := exemplo)
  )
