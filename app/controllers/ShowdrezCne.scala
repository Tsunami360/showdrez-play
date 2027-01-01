package controllers

// showdrez-play: páginas do selo "CNE verificada" (/account/cne) e da faixa do organizador.

import play.api.data.Form
import play.api.data.Forms.*
import play.api.mvc.Result

import lila.app.*

final class ShowdrezCne(env: Env) extends LilaController(env):

  private def api = env.showdrezCne

  private val linkForm = Form(single("link" -> nonEmptyText(maxLength = 3000)))

  def form = Auth { ctx ?=> me ?=>
    Ok.page(views.showdrez.cnePage(api.selo(me.userId), api.api, none))
  }

  def verificar = AuthBody { ctx ?=> me ?=>
    bindForm(linkForm)(
      _ =>
        BadRequest.page(views.showdrez.cnePage(api.selo(me.userId), api.api, "Cole o link do QR code.".some)),
      link =>
        api
          .verificar(me.userId, ctx.ip, link)
          .flatMap:
            case Right(s) =>
              Redirect(routes.ShowdrezCne.form).flashSuccess(
                lila.core.i18n.tres(
                  s"CNE verificada: edição ${s.edicao}.",
                  s"CNE verified: ${s.edicao} edition.",
                  s"CNE verificada: edición ${s.edicao}."
                )
              )
            case Left(erro) =>
              BadRequest.page(views.showdrez.cnePage(api.selo(me.userId), api.api, erro.some))
    )
  }

  def remover = AuthBody { ctx ?=> me ?=>
    api
      .remover(me.userId)
      .inject(
        Redirect(routes.ShowdrezCne.form)
          .flashSuccess(lila.core.i18n.tres("Selo removido.", "Badge removed.", "Insignia quitada."))
      )
  }

  // ---- faixa do organizador: só existe com showdrez.organizador.enabled = true ----

  private def comDono(tipo: String, id: String)(f: (String, String) => Fu[Result])(using
      ctx: Context,
      me: Me
  ): Fu[Result] =
    if !api.organizadorLigado then notFound
    else
      val dono: Fu[Option[(UserId, String)]] = tipo match
        case "torneio" =>
          env.tournament.tournamentRepo
            .byId(TourId(id))
            .map(_.map(t => t.createdBy -> routes.Tournament.show(t.id).url))
        case "suico" =>
          env.swiss.cache.swissCache
            .byId(SwissId(id))
            .map(_.map(s => s.createdBy -> routes.Swiss.show(s.id).url))
        case _ => fuccess(none)
      dono.flatMap:
        case Some((criador, volta)) if me.is(criador) => f(s"$tipo:$id", volta)
        case _ => notFound

  private val orgForm = Form(
    tuple(
      "nome" -> text(maxLength = 80),
      "logo" -> text(maxLength = 500),
      "link" -> text(maxLength = 500)
    )
  )

  def organizador(tipo: String, id: String) = Auth { ctx ?=> me ?=>
    comDono(tipo, id): (chave, volta) =>
      Ok.page(views.showdrez.organizadorPage(tipo, id, api.organizador(chave), volta))
  }

  def organizadorGravar(tipo: String, id: String) = AuthBody { ctx ?=> me ?=>
    comDono(tipo, id): (chave, volta) =>
      bindForm(orgForm)(
        _ =>
          Redirect(routes.ShowdrezCne.organizador(tipo, id)).flashFailure(
            lila.core.i18n.tres("Confira os campos.", "Check the fields.", "Revisa los campos.")
          ),
        (nome, logo, link) =>
          api
            .gravarOrganizador(chave, nome, logo, link)
            .inject(
              Redirect(volta)
                .flashSuccess(lila.core.i18n.tres("Faixa salva.", "Banner saved.", "Banda guardada."))
            )
      )
  }
