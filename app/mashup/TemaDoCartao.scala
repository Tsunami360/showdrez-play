package lila.app
package mashup

import play.api.mvc.RequestHeader

import lila.common.HTTPRequest.queryStringGet
import lila.core.game.Game
import lila.game.CartaoPartida
import lila.pref.{ PieceSet, PrefApi, Theme }

/** showdrez-play: tabuleiro e peças do cartão da partida. O link do botão "Compartilhar" traz o tema de quem
  * compartilhou (?b=brown&p=cburnett); sem ele, vale o tema salvo de um dos jogadores. Nome desconhecido vira
  * o padrão do site.
  */
object TemaDoCartao:

  def apply(game: Game, prefApi: PrefApi)(using RequestHeader, Executor): Fu[CartaoPartida.Tema] =
    val b = queryStringGet("b")
    val p = queryStringGet("p")
    val salvo =
      if b.isDefined && p.isDefined then fuccess(none)
      else CartaoPartida.donoDoTema(game).traverse(prefApi.byId)
    salvo.map: pref =>
      CartaoPartida.Tema(
        tabuleiro = Theme(b.orElse(pref.map(_.theme))).name,
        pecas = PieceSet.get(p.orElse(pref.map(_.pieceSet))).name,
        doLink = b.isDefined || p.isDefined
      )
