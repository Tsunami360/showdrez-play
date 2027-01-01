package lila.round
package ui

import chess.Square
import chess.variant.{ Crazyhouse, Variant }

import lila.ui.*
import lila.ui.ScalatagsTemplate.{ *, given }

final class RoundUi(helpers: Helpers, gameUi: lila.game.ui.GameUi):
  import helpers.{ *, given }

  def RoundPage(variant: Variant, title: String)(using ctx: Context) =
    Page(title)
      .css(if variant == Crazyhouse then "round.zh" else "round")
      .css(ctx.pref.hasKeyboardMove.option("keyboardMove"))
      .css(ctx.pref.hasVoice.option("voice"))
      .css(ctx.blind.option("round.nvui"))
      .i18nOpt(ctx.pref.hasVoice, _.voiceCommands)
      .i18nOpt(ctx.speechSynthesis, _.nvui)
      .i18nOpt(ctx.blind, _.keyboardMove, _.variant)
      .flag(_.zoom)
      .csp(_.withWebAssembly)

  def povOpenGraph(pov: Pov)(using Translate) =
    OpenGraph(
      image = routeUrl(routes.Export.gameThumbnail(pov.gameId, None, None)).some,
      title = titleGame(pov.game),
      url = routeUrl(routes.Round.watcher(pov.gameId, pov.color)),
      description = describePov(pov)
    )

  def others(playing: UrgentGames, simul: Option[Frag])(using Context) =
    val switchId = "round-toggle-autoswitch"
    frag(
      h3(
        simul | frag(trans.site.currentGames()),
        form3.cmnToggleWrap(st.title := trans.site.automaticallyProceedToNextGameAfterMoving.txt())(
          trans.site.autoSwitch(),
          form3.cmnToggle(switchId, switchId, checked = false)
        )
      ),
      div(cls := "now-playing"):
        val (myTurn, otherTurn) = playing.value.partition(_.isMyTurn)
        (myTurn ++ otherTurn.take(8 - myTurn.size))
          .take(12)
          .map: pov =>
            a(href := routes.Round.player(pov.fullId), cls := pov.isMyTurn.option("my_turn"))(
              span(
                cls := s"mini-game mini-game--init ${pov.game.variant.key} is2d",
                gameUi.mini.renderState(pov)
              )(gameUi.mini.cgWrap),
              span(cls := "meta")(
                playerUsername(
                  pov.opponent.light,
                  pov.opponent.userId.flatMap(lightUserSync),
                  withRating = false,
                  withTitle = true
                ),
                span(cls := "indicator")(
                  if pov.isMyTurn then
                    pov.remainingSeconds
                      .fold[Frag](trans.site.yourTurn())(secondsFromNow(_, alwaysRelative = true))
                  else nbsp
                )
              )
            )
    )

  // showdrez-play: em pt, en ou es (é o texto do cartão quando alguém compartilha a partida)
  def describePov(pov: Pov)(using Translate) =
    import pov.*
    import lila.ui.CartaoPt
    val p1 = CartaoPt.jogador(playerText(game.whitePlayer, withRating = true))
    val p2 = CartaoPt.jogador(playerText(game.blackPlayer, withRating = true))
    def nome(p: lila.core.game.Player) = CartaoPt.jogador(playerText(p))
    val tipo =
      if game.sourceIs(_.Import) then tres("importada", "imported", "importada")
      else
        val ritmo = CartaoPt.ritmo(chess.Speed(game.clock.map(_.config))).toLowerCase
        val relogio = game.clock.so(c => s" (${c.config.show})")
        s"$ritmo$relogio, ${CartaoPt.modalidade(game.rated)}"
    val variant =
      if game.variant == chess.variant.FromPosition then
        tres(", a partir de uma posição", ", from a custom position", ", a partir de una posición")
      else game.variant.exotic.so(s", ${game.variant.name}")
    import chess.Status.*
    val result = (game.winner, game.loser, game.status) match
      case (Some(w), _, Mate) =>
        tres(
          s"${nome(w)} venceu por xeque-mate",
          s"${nome(w)} won by checkmate",
          s"${nome(w)} ganó por jaque mate"
        )
      case (_, _, Aborted | NoStart) => gameUi.abortReason(game).txt()
      case (_, Some(l), Resign | Timeout | Cheat | NoStart) =>
        tres(s"${nome(l)} abandonou", s"${nome(l)} resigned", s"${nome(l)} abandonó")
      case (_, Some(l), Outoftime) =>
        tres(s"${nome(l)} perdeu no tempo", s"${nome(l)} ran out of time", s"${nome(l)} perdió por tiempo")
      case (Some(w), _, _) => tres(s"${nome(w)} venceu", s"${nome(w)} won", s"${nome(w)} ganó")
      case (_, _, Draw | Stalemate | UnknownFinish) => tres("Empate", "Draw", "Tablas")
      case _ if game.finished => tres("Partida encerrada", "Game over", "Partida finalizada")
      case _ => tres("Partida em andamento", "Game in progress", "Partida en curso")
    val moves = CartaoPt.lances((game.ply.value - game.startedAtPly.value + 1) / 2)
    val convite = if game.finishedOrAborted then
      tres("Veja e analise a partida.", "Replay and analyse the game.", "Mira y analiza la partida.")
    else tres("Clique para assistir.", "Click to watch.", "Haz clic para mirar.")
    tres(
      s"$p1 x $p2. Partida $tipo$variant. $result, $moves. $convite",
      s"$p1 vs $p2. Game: $tipo$variant. $result, $moves. $convite",
      s"$p1 vs $p2. Partida $tipo$variant. $result, $moves. $convite"
    )

  def povChessground(pov: Pov)(using ctx: Context): Frag =
    val orient = pov.color
    val lastMove = pov.game.history.lastMove
      .map(_.origDest)
      .so: (orig, dest) =>
        List(orig, dest)
    chessgroundWrap:
      cgBoard:
        raw:
          if ctx.pref.is3d then ""
          else
            def top(p: Square) = orient.fold(7 - p.rank.value, p.rank.value) * 12.5
            def left(p: Square) = orient.fold(p.file.value, 7 - p.file.value) * 12.5
            val highlights = ctx.pref.highlight
              .so(lastMove.distinct.map { pos =>
                s"""<square class="last-move" style="top:${top(pos)}%;left:${left(pos)}%"></square>"""
              })
              .mkString("")
            val pieces =
              if pov.player.blindfold then ""
              else
                pov.game.position.pieces
                  .map: (pos, piece) =>
                    val klass = s"${piece.color.name} ${piece.role.name}"
                    s"""<piece class="$klass" style="top:${top(pos)}%;left:${left(pos)}%"></piece>"""
                  .mkString("")
            s"$highlights$pieces"

  def roundAppPreload(pov: Pov)(using Context): Tag =
    div(cls := "round__app")(
      div(cls := "round__app__board main-board")(povChessground(pov)),
      div(cls := "col1-rmoves-preload")
    )

  object blindLobby:

    def apply(games: UrgentGames)(using Context) =
      div(
        h2(trans.swiss.ongoingGames(games.value.size)),
        games.value.nonEmpty.option(ongoingGames(games)),
        div(cls := "lobby__app")
      )

    private def ongoingGames(games: UrgentGames)(using Context) =
      val (myTurn, opTurn) = games.value.partition(_.isMyTurn)
      frag(
        h3(trans.site.yourTurn(), " : ", trans.site.nbGames.plural(myTurn.size, myTurn.size.localize)),
        ul(myTurn.map(renderGame)),
        h3(
          trans.site.waitingForOpponent(),
          " : ",
          trans.site.nbGames.plural(opTurn.size, opTurn.size.localize)
        ),
        ul(opTurn.map(renderGame))
      )

    private def renderGame(pov: Pov)(using Context) =
      li(
        a(href := gameUrl(pov.game, pov.color))(
          playerText(pov.opponent),
          " ",
          pov.isMyTurn.so(pov.remainingSeconds).map(secondsFromNow(_, alwaysRelative = true))
        )
      )
