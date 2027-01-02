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

  // showdrez-play: o cartão da partida no WhatsApp e nas redes sociais
  def povOpenGraph(pov: Pov, tema: lila.game.CartaoPartida.Tema)(using Translate) =
    import lila.game.CartaoPartida
    val cartao = CartaoPartida(pov.game)(using lightUserSync)
    // as redes guardam a imagem pelo endereço: nele vão o tema e o lance
    val imagem = routeUrl:
      routes.Export.cartaoPartida(pov.gameId, CartaoPartida.idioma, tema.tabuleiro.some, tema.pecas.some)
    val pagina = routeUrl(routes.Round.watcher(pov.gameId, pov.color))
    OpenGraph(
      image = Url(s"${imagem.value}&v=${cartao.versao}").some,
      imagemLarga = true,
      title = cartao.titulo,
      // o Facebook relê a página por este endereço: sem o tema, ele trocaria o cartão
      url = if tema.doLink then Url(s"${pagina.value}?${tema.parametros}") else pagina,
      description = cartao.descricao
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
