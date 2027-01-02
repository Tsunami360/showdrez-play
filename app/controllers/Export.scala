package controllers

import chess.format.{ Fen, Uci }
import chess.variant.Variant
import org.apache.pekko.stream.scaladsl.*
import org.apache.pekko.util.ByteString
import play.api.mvc.Result

import lila.app.{ *, given }
import lila.core.id.PuzzleId
import lila.pref.{ PieceSet, Theme }

final class Export(env: Env) extends LilaController(env):

  private def exportImageOf[A](fetch: Fu[Option[A]])(convert: A => Fu[Result])(using Context) =
    Found(fetch): res =>
      limit.exportImage(((), req.ipAddress), rateLimited)(convert(res))

  def gif(
      id: GameId,
      color: Color,
      theme: Option[String],
      piece: Option[String]
  ) = Anon:
    Found(env.game.gameRepo.gameWithInitialFen(id)): g =>
      limit.exportGif(((), req.ipAddress), rateLimited):
        val options = lila.game.GifExport.Options.fromReq
        val filename = s"showdrez-game-${g.game.id}-${color.name}.gif"
        stream(filename, cache = if g.game.finishedOrAborted then 10.days else 10.seconds):
          for
            analysis <- options.glyphs.so(env.analyse.repo.byGame(g.game))
            source <- env.game.gifExport.fromPov(
              Pov(g.game, color),
              g.fen,
              Theme(theme).name,
              PieceSet.get(piece).name,
              analysis,
              options
            )
          yield source

  def legacyGameThumbnail(id: GameId, theme: Option[String], piece: Option[String]) = Anon:
    MovedPermanently(routes.Export.gameThumbnail(id, theme, piece).url).publicCache(1.day)

  def gameThumbnail(id: GameId, theme: Option[String], piece: Option[String]) = Anon:
    exportImageOf(env.game.gameRepo.game(id)) { game =>
      val filename = s"showdrez-game-${game.id}-thumbnail.gif"
      env.game.gifExport
        .gameThumbnail(game, Theme(theme).name, PieceSet.get(piece).name)
        .pipe(stream(filename, cache = if game.finishedOrAborted then 10.days else 10.seconds))
    }

  // showdrez-play: og:image da partida (CartaoPartida). Fora de /game/, que o robots.txt fecha.
  @annotation.nowarn("msg=unused") // b e p (tema) são lidos do pedido em TemaDoCartao
  def cartaoPartida(id: GameId, l: Option[String], b: Option[String], p: Option[String]) = Anon:
    exportImageOf(env.round.proxyRepo.game(id)): game =>
      lila.app.mashup
        .TemaDoCartao(game, env.pref.api)
        .flatMap: tema =>
          env.game.gifExport.cartao(game, tema)(using env.translator.to(lila.game.CartaoPartida.lang(l)))
        .map: imagem =>
          Ok.chunked(imagem)
            .publicCache(if game.finishedOrAborted then 10.days else 10.seconds)
            .as("image/jpeg")
        .recover:
          // gerador parado: o link fica com a arte padrão, e não sem imagem
          case _: lila.game.GifExport.UpstreamStatus | _: java.io.IOException =>
            Redirect(UiEnv.assetFullUrl(lila.web.ui.OpenGraph.imagemPadrao).value)

  def puzzleThumbnail(id: PuzzleId) = Anon: ctx ?=>
    exportImageOf(env.puzzle.api.puzzle.find(id)): puzzle =>
      env.game.gifExport
        .thumbnail(
          position = puzzle.boardAfterInitialMove.err(s"invalid puzzle ${puzzle.id}"),
          lastMove = puzzle.line.head.some,
          orientation = puzzle.color,
          theme = ctx.pref.theme,
          piece = ctx.pref.pieceSet,
          description = s"puzzleThumbnail ${puzzle.id}"
        )
        .pipe(stream(s"showdrez-puzzle-${puzzle.id}.gif"))

  def fenThumbnail(
      fen: String,
      color: Option[Color],
      lastMove: Option[Uci],
      variant: Option[Variant.LilaKey],
      theme: Option[String],
      piece: Option[String]
  ) = Anon:
    exportImageOf(fuccess(Fen.read(Variant.orDefault(variant), Fen.Full.clean(fen)))): position =>
      env.game.gifExport
        .thumbnail(
          position = position,
          lastMove = lastMove,
          orientation = color | Color.white,
          theme = Theme(theme).name,
          piece = PieceSet.get(piece).name,
          description = s"fenThumbnail $fen"
        )
        .pipe(stream("showdrez-fen.gif"))

  private def stream(filename: String, cache: FiniteDuration = 10.days)(
      upstream: Fu[Source[ByteString, ?]]
  ): Fu[Result] = upstream
    .map: stream =>
      Ok.chunked(stream)
        .publicCache(cache)
        .as("image/gif")
        .asAttachmentStream(filename)
    .recover:
      case lila.game.GifExport.UpstreamStatus(code) => Status(code)
      // showdrez-play: gerador parado não é erro do site
      case _: java.io.IOException => ServiceUnavailable
