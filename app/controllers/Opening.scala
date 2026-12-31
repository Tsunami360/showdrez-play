package controllers

import lila.app.{ *, given }
import lila.common.HTTPRequest
import lila.core.security.IsProxy
import lila.opening.OpeningQuery.queryFromUrl

final class Opening(env: Env) extends LilaController(env):

  // showdrez-play: as páginas de abertura dependem do lila-openingexplorer, que não está instalado.
  private def semExplorador = Redirect(routes.UserAnalysis.index)

  def index(q: Option[String] = None) = Anon(semExplorador)

  def byKeyAndMoves(key: String, moves: String) = Anon(semExplorador)

  def config(thenTo: String) = OpenBody:
    NoCrawlersRes:
      val redir = Redirect:
        HTTPRequest.referer | {
          if thenTo.isEmpty || thenTo == "index" then routes.Opening.index().url
          else if thenTo.startsWith("q:") then routes.Opening.index(thenTo.drop(2).some).url
          else routes.Opening.byKeyAndMoves(thenTo, "").url
        }
      bindForm(lila.opening.OpeningConfig.form)(
        _ => redir,
        cfg => redir.withCookies(env.opening.config.write(cfg))
      )

  def wikiWrite(key: String, moves: String) = SecureBody(_.OpeningWiki) { ctx ?=> me ?=>
    env.opening.api
      .lookup(queryFromUrl(key, moves.some), IsProxy.empty)
      .map(_.flatMap(_.query.exactOpening))
      .orNotFound: op =>
        val redirect = Redirect(routes.Opening.byKeyAndMoves(key, moves))
        bindForm(lila.opening.OpeningWiki.form)(
          _ => redirect,
          text =>
            for _ <- env.opening.wiki.write(op, text, me.userId)
            yield
              env.irc.api.openingEdit(me.light, key, moves)
              redirect
        )
  }

  def tree = Anon(semExplorador)
