package controllers
import play.api.mvc.Result

import lila.app.{ *, given }
import lila.core.id.{ CmsPageKey, TitleRequestId }
import lila.title.TitleRequest

final class TitleVerify(env: Env, cmsC: => Cms, reportC: => report.Report, userC: => User, modC: => Mod)
    extends LilaController(env):

  import env.title.api
  import views.title.ui

  private def inSiteMenu(title: Option[String] = None)(using Context) =
    views.site.ui
      .SitePage(title | tituloDaPagina, "title", "page box box-pad force-ltr")
      .css("bits.titleRequest")

  private def tituloDaPagina(using Context) =
    lila.core.i18n.tres("Verificação de título", "Title verification", "Verificación de título")

  private def paginaDe(req: TitleRequest)(using Context) =
    inSiteMenu(
      req.deTreinador.option(
        lila.core.i18n.tres("Selo de treinador", "Coach badge", "Insignia de entrenador")
      )
    )

  // ---- showdrez-play: selo de treinador ("Sou treinador" nas configurações da conta) ----

  private def paginaSelo(using Context)(body: scalatags.Text.all.Frag) =
    views.account.ui
      .AccountPage(lila.core.i18n.tres("Sou treinador", "I am a coach", "Soy entrenador"), "treinador")
      .css("bits.titleRequest")(body)

  def selo = Auth { _ ?=> me ?=>
    api
      .getCurrent(deTreinador = true)
      .flatMap:
        case Some(req) => Redirect(routes.TitleVerify.show(req.id))
        case None => Ok.async(ui.createSelo(paginaSelo, env.title.form.createSelo))
  }

  // novo pedido: só se não houver outro em aberto
  private def semPedidoAberto(f: => Fu[Result])(using Me): Fu[Result] =
    api
      .getCurrent(deTreinador = true)
      .flatMap:
        case Some(req) if !req.approved && !req.status.is(_.removed) =>
          Redirect(routes.TitleVerify.show(req.id))
        case _ => f

  def novoSelo = Auth { _ ?=> me ?=>
    semPedidoAberto:
      Ok.async(ui.createSelo(paginaSelo, env.title.form.createSelo))
  }

  def createSelo = AuthBody { _ ?=> me ?=>
    semPedidoAberto:
      bindForm(env.title.form.createSelo)(
        err => BadRequest.async(ui.createSelo(paginaSelo, err)),
        data => api.create(data).map(req => Redirect(routes.TitleVerify.show(req.id)))
      )
  }

  def removerSelo(id: TitleRequestId) = Auth { _ ?=> me ?=>
    Found(api.getForMe(id)): req =>
      req.data.selo
        .ifTrue(req.approved)
        .so: s =>
          for
            _ <- env.user.repo.removeSelo(req.userId, s)
            _ <- api.marcarRetirado(req)
            _ <- env.coach.ligado.so(
              env.user.repo.removePermission(req.userId, lila.core.perm.Permission.Coach)
            )
            _ = env.user.lightUserApi.invalidate(req.userId)
            _ <- env.user.noteApi.write(
              req.userId,
              s"Selo de treinador ${s.sigla} removido por ${me.username}. ${routeUrl(routes.TitleVerify.show(req.id))}",
              modOnly = true,
              dox = false
            )
          yield ()
        .inject(Redirect(routes.TitleVerify.show(req.id)).flashSuccess)
  }

  private def seloAprovado(req: TitleRequest, s: lila.core.SeloTreinador)(using Me) =
    for
      _ <- env.user.repo.setSelo(req.userId, s)
      // com a página de professores ligada, o selo já dá acesso ao perfil de treinador
      _ <- env.coach.ligado.so(env.user.repo.addPermission(req.userId, lila.core.perm.Permission.Coach))
      _ = env.user.lightUserApi.invalidate(req.userId)
      _ <- env.user.noteApi.write(
        req.userId,
        s"Selo de treinador ${s.sigla} aprovado. ${routeUrl(routes.TitleVerify.show(req.id))}",
        modOnly = true,
        dox = false
      )
    yield ()

  def index = Auth { _ ?=> me ?=>
    cmsC.orCreateOrNotFound(CmsPageKey("title-verify-index")): page =>
      api
        .getCurrent(deTreinador = false)
        .flatMap:
          case Some(req) => Redirect(routes.TitleVerify.show(req.id))
          case None => Ok.async(ui.index(inSiteMenu(page.title.some), views.cms.pageContent(page)))
  }

  def form = Auth { _ ?=> _ ?=>
    Ok.async(ui.create(inSiteMenu(), env.title.form.create))
  }

  def create = AuthBody { _ ?=> _ ?=>
    bindForm(env.title.form.create)(
      err => BadRequest.async(ui.create(inSiteMenu(), err)),
      data =>
        api
          .create(data)
          .map: req =>
            Redirect(routes.TitleVerify.show(req.id))
    )
  }

  def show(id: TitleRequestId) = Auth { _ ?=> me ?=>
    Found(api.getForMe(id)): req =>
      if req.userId.is(me)
      then
        if req.isRejectedButCanTryAgain
        then api.tryAgain(req).inject(Redirect(routes.TitleVerify.show(id)))
        else Ok.async(ui.edit(paginaDe(req), env.title.form.edit(req), req))
      else
        for
          data <- getModData(req)
          similar <- api.findSimilar(req)
          page <- renderPage(views.title.mod.show(req, similar, data))
        yield Ok(page)
  }

  private def getModData(req: TitleRequest)(using Context)(using me: Me) =
    for
      user <- env.user.api.byId(req.userId).orFail(s"User ${req.userId} not found")
      users <- env.security.userLogins(user, 100)
      logins <- userC.loginsTableData(user, users, 100)
      fide <- req.data.fideId.so(env.fide.playerApi.fetch)
    yield views.title.mod.ModData(
      mod = me,
      user = user,
      fide = fide,
      logins = logins,
      renderIp = env.mod.ipRender.apply
    )

  // showdrez-play: selo já aprovado ou retirado não pode mais ser editado nem decidido de novo
  private def seEmAberto(req: TitleRequest)(f: => Fu[Result]): Fu[Result] =
    if req.deTreinador && (req.approved || req.status.is(_.removed))
    then Redirect(routes.TitleVerify.show(req.id))
    else f

  def update(id: TitleRequestId) = AuthBody { _ ?=> me ?=>
    Found(api.getForMe(id)): req =>
      seEmAberto(req):
        bindForm(env.title.form.of(req))(
          err => BadRequest.async(ui.edit(paginaDe(req), err, req)),
          data =>
            api
              .update(req, data)
              .map: req =>
                val redir = Redirect(routes.TitleVerify.show(req.id))
                if req.status == TitleRequest.Status.building then redir
                else redir.flashSuccess
        )
  }

  def cancel(id: TitleRequestId) = Auth { _ ?=> me ?=>
    Found(api.getForMe(id)): req =>
      api
        .delete(req)
        .inject:
          Redirect(if req.deTreinador then routes.TitleVerify.selo else routes.TitleVerify.index).flashSuccess
  }

  def image(id: TitleRequestId, tag: String) = AuthBody(lila.web.HashedMultiPart(parse)) { ctx ?=> me ?=>
    Found(api.getForMe(id)): req =>
      ctx.body.body.file("image") match
        case Some(image) =>
          limit.imageUpload(rateLimited):
            api.image
              .upload(req, image, tag)
              .inject(Ok)
              .recover:
                case e: Exception => BadRequest(lila.core.i18n.Avisos(e.getMessage))
        case None => api.image.delete(req, tag).inject(Ok)
  }

  // showdrez-play: a foto sai do MongoDB, só para o dono do pedido e quem aprova títulos
  def imageShow(id: TitleRequestId, tag: String) = Auth { _ ?=> me ?=>
    Found(api.getForMe(id)): req =>
      Found(api.image.get(req, tag)): img =>
        Ok(img.bytes).as(img.contentType).withHeaders(CACHE_CONTROL -> "private, no-store")
  }

  def queue = Secure(_.TitleRequest) { ctx ?=> me ?=>
    for
      reqs <- api.queue(30)
      treinadores <- api.treinadores(200)
      (scores, pending) <- reportC.getScores
      page <- renderPage(views.title.mod.queue(reqs, treinadores, scores, pending))
    yield Ok(page)
  }

  def process(id: TitleRequestId) = SecureBody(_.TitleRequest) { ctx ?=> me ?=>
    Found(api.getForMe(id)): req =>
      seEmAberto(req):
        bindForm(env.title.form.process)(
          err => Redirect(routes.TitleVerify.show(req.id)).flashFailure(err.toString),
          data =>
            for
              req <- api.process(req, data)
              _ <- req.approved.so(req.data.selo.fold(onApproved(req))(seloAprovado(req, _)))
              next <- api.queue(1).map(_.headOption)
            yield Redirect(
              next.fold(routes.TitleVerify.queue)(r => routes.TitleVerify.show(r.id))
            ).flashSuccess
        )
  }

  private def onApproved(req: TitleRequest)(using Me) =
    for
      user <- env.user.api.byId(req.userId).orFail(s"User ${req.userId} not found")
      _ <- modC.doSetTitle(user.id, req.data.title)
      url = routeUrl(routes.TitleVerify.show(req.id))
      note = s"Title verified: ${req.data.title.so(_.value)}. Public: ${
          if req.data.public then "Yes" else "No"
        }. $url"
      _ <- env.user.noteApi.write(user.id, note, modOnly = true, dox = false)
      _ <- req.data.public.so:
        env.user.repo.setRealName(user.id, req.data.realName)
      _ <- req.data.coach.so:
        env.user.repo.addPermission(user.id, lila.core.perm.Permission.Coach)
      _ <- req.data.coach.so:
        env.mailer.automaticEmail.onBecomeCoach(user)
    yield ()
