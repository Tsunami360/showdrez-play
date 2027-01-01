package lila.game

import play.api.i18n.Lang

import lila.core.{ LightUser, TituloBr }
import lila.core.game.{ Game, Player }

object Namer extends lila.core.game.Namer:

  def playerTextBlocking(player: Player, withRating: Boolean = false, lang: Lang = TituloBr.padrao)(using
      lightUser: LightUser.GetterSync
  ): String =
    playerTextUser(player, player.userId.flatMap(lightUser), withRating, lang)

  def playerText(player: Player, withRating: Boolean = false, lang: Lang = TituloBr.padrao)(using lightUser: LightUser.Getter): Fu[String] =
    player.userId
      .so(lightUser)
      .dmap:
        playerTextUser(player, _, withRating, lang)

  private def playerTextUser(player: Player, user: Option[LightUser], withRating: Boolean, lang: Lang): String =
    player.aiLevel match
      case Some(level) => s"Stockfish level $level"
      case None =>
        user.fold(player.name.fold("Anon.")(_.value)): u =>
          ratingString(player)
            .ifTrue(withRating)
            .fold(TituloBr.comNome(u)(using lang)): rating => // showdrez-play: sigla conforme o idioma
              s"${TituloBr.comNome(u)(using lang)} ($rating)"

  def gameVsTextBlocking(game: Game, withRatings: Boolean = false, lang: Lang = TituloBr.padrao)(using
      lightUser: LightUser.GetterSync
  ): String =
    s"${playerTextBlocking(game.whitePlayer, withRatings, lang)} - ${playerTextBlocking(game.blackPlayer, withRatings, lang)}"

  def gameVsText(game: Game, withRatings: Boolean = false, lang: Lang = TituloBr.padrao)(using lightUser: LightUser.Getter): Fu[String] =
    game.whitePlayer.userId.so(lightUser).zip(game.blackPlayer.userId.so(lightUser)).dmap { (wu, bu) =>
      s"${playerTextUser(game.whitePlayer, wu, withRatings, lang)} - ${playerTextUser(game.blackPlayer, bu, withRatings, lang)}"
    }

  def ratingString(p: Player): Option[String] =
    p.rating.map: rating =>
      s"$rating${p.provisional.yes.so("?")}"
