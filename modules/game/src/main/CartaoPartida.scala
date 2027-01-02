package lila.game

import chess.format.{ Fen, UciDump }
import chess.{ Color, Status }
import play.api.libs.json.*

import lila.core.i18n.{ Translate, tres }
import lila.core.{ LightUser, TituloBr }
import lila.core.game.{ Game, Player }
import lila.game.GameExt.*
import lila.ui.CartaoPt

/** showdrez-play: o que aparece quando alguém compartilha o link da partida: título, descrição e o cartão
  * 1200×630, desenhado pelo nosso gerador (showdrez/gif/cartao.rs). O texto do botão "Compartilhar" é montado
  * no navegador, com as mesmas frases: ui/lib/src/game/compartilhar.ts.
  */
final class CartaoPartida(game: Game)(using lightUser: LightUser.GetterSync)(using t: Translate):

  private case class Jogador(titulo: Option[String], nome: String, rating: Option[String]):
    def completo = s"${titulo.so(_ + " ")}$nome${rating.so(r => s" ($r)")}"

  private def jogador(p: Player): Jogador = p.aiLevel match
    case Some(nivel) => Jogador(none, CartaoPt.jogador(s"Stockfish level $nivel"), none)
    case None =>
      val user = p.userId.flatMap(lightUser)
      Jogador(
        user.flatMap(_.title).map(TituloBr.sigla(_)(using t.lang)),
        user.map(_.name.value).orElse(p.name.map(_.value)) | tres("Anônimo", "Anonymous", "Anónimo"),
        Namer.ratingString(p)
      )

  private val brancas = jogador(game.whitePlayer)
  private val pretas = jogador(game.blackPlayer)

  private val cancelada = game.status == Status.Aborted
  private val aoVivo = !game.finishedOrAborted && !game.isPgnImport
  private val empate =
    game.finished && game.winnerColor.isEmpty && game.status != Status.UnknownFinish

  private val nbLances = (game.ply.value - game.startedAtPly.value + 1) / 2
  private val lances = CartaoPt.lances(nbLances)

  val ritmo: String =
    val base = game.clock match
      case Some(c) => s"${CartaoPt.ritmo(game.speed)} ${c.config.show}"
      case None if game.isPgnImport => tres("Partida importada", "Imported game", "Partida importada")
      case None if game.daysPerTurn.isEmpty => CartaoPt.semRelogio
      case None => CartaoPt.ritmo(game.speed)
    base + game.variant.exotic.so(s" · ${game.variant.name}")

  private val resultado: String = game.winnerColor match
    case Some(cor) =>
      // dois anônimos têm o mesmo nome: aí quem vence é a cor
      if brancas.nome == pretas.nome then
        cor.fold(
          tres("As brancas venceram", "White won", "Las blancas ganaron"),
          tres("As pretas venceram", "Black won", "Las negras ganaron")
        )
      else
        val nome = cor.fold(brancas, pretas).nome
        tres(s"$nome venceu", s"$nome won", s"$nome ganó")
    case None =>
      if cancelada then tres("Partida cancelada", "Game aborted", "Partida cancelada")
      else if empate then tres("Empate", "Draw", "Tablas")
      else if aoVivo then tres("Partida em andamento", "Game in progress", "Partida en curso")
      else tres("Partida encerrada", "Game over", "Partida finalizada")

  // "Trapaça detectada" não vai no link: a página da partida já informa
  private val como: String =
    val semMaterial =
      tres("por material insuficiente", "by insufficient material", "por material insuficiente")
    (game.status, game.winnerColor.isDefined) match
      case (Status.Mate, _) => tres("por xeque-mate", "by checkmate", "por jaque mate")
      case (Status.Resign | Status.Timeout, true) =>
        tres("por abandono", "by resignation", "por abandono")
      case (Status.Outoftime, true) => tres("por tempo", "on time", "por tiempo")
      case (Status.NoStart, true) => tres("por ausência", "by forfeit", "por incomparecencia")
      case (Status.VariantEnd, _) =>
        tres("pela regra da variante", "by variant rules", "por la regla de la variante")
      case (Status.Stalemate, _) => tres("por afogamento", "by stalemate", "por ahogado")
      case (Status.Outoftime | Status.InsufficientMaterialClaim, false) => semMaterial
      case (Status.Draw, _) =>
        game.drawReason match
          case Some(DrawReason.MutualAgreement) => tres("por acordo", "by agreement", "por acuerdo")
          case Some(DrawReason.FiftyMoves) =>
            tres("pela regra dos 50 lances", "by the 50-move rule", "por la regla de los 50 movimientos")
          case Some(DrawReason.ThreefoldRepetition) =>
            tres("por repetição", "by repetition", "por repetición")
          case Some(DrawReason.InsufficientMaterial) => semMaterial
          case None => ""
      case _ => ""

  private val frase: String =
    if aoVivo then s"${tres("Ao vivo", "Live", "En vivo")} · $lances"
    else if cancelada then resultado
    else
      List(resultado, como, (nbLances > 0).so(s"${tres("em", "in", "en")} $lances"))
        .filter(_.nonEmpty)
        .mkString(" ")

  def titulo: String = s"${brancas.completo} × ${pretas.completo}"

  def descricao: String = s"$frase · $ritmo · Showdrez Play"

  /* Redes sociais guardam a imagem pelo endereço: ele muda a cada lance e quando a partida acaba. */
  def versao: String = s"${game.ply}${game.finishedOrAborted.so("f")}"

  /* O pedido ao gerador. Mesmo conteúdo, mesma imagem: é por ele que a guarda reconhece o cartão pronto. */
  def json(tema: CartaoPartida.Tema): JsObject =
    val posicao = game.chess.position
    def placar(cor: Color) =
      if empate then "½" else game.winnerColor.so(v => if v == cor then "1" else "0")
    def lado(j: Jogador, cor: Color) = Json.obj(
      "titulo" -> j.titulo.getOrElse(""),
      "nome" -> j.nome,
      "rating" -> j.rating.getOrElse(""),
      "placar" -> placar(cor),
      "venceu" -> game.winnerColor.has(cor)
    )
    Json
      .obj(
        "fen" -> Fen.write(posicao).value,
        "theme" -> tema.tabuleiro,
        "piece" -> tema.pecas,
        "white" -> lado(brancas, Color.White),
        "black" -> lado(pretas, Color.Black),
        "ritmo" -> ritmo,
        "lances" -> lances,
        "resultado" -> resultado,
        "detalhe" -> (if aoVivo then lances else como)
      )
      .add("lastMove" -> game.history.lastMove.map(UciDump.lastMove(_, posicao)))
      .add("check" -> posicao.checkSquare.map(_.key))
      .add("aoVivo" -> aoVivo.option(tres("AO VIVO", "LIVE", "EN VIVO")))

object CartaoPartida:

  /** @param doLink o link trouxe o tema (?b=…&p=…), e o endereço da página precisa mantê-lo */
  case class Tema(tabuleiro: String, pecas: String, doLink: Boolean = false):
    def parametros = s"b=$tabuleiro&p=$pecas"

  /* De quem é o tema quando o link não diz: do vencedor ou, sem vencedor, das brancas; se um só tem conta, dele. */
  def donoDoTema(game: Game): Option[UserId] =
    val cor = game.winnerColor | Color.White
    game.player(cor).userId.orElse(game.player(!cor).userId)

  /* Idioma no endereço da imagem. Sem ele é português, como na prévia, que não informa idioma. */
  def idioma(using t: Translate): Option[String] = tres("", "en", "es").some.filter(_.nonEmpty)

  def lang(idioma: Option[String]): play.api.i18n.Lang = idioma match
    case Some("en") => TituloBr.internacional
    case Some("es") => play.api.i18n.Lang("es", "ES")
    case _ => TituloBr.padrao
