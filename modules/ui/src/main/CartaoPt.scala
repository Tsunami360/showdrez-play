package lila.ui

import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** showdrez-play: textos em português dos cartões de compartilhamento (og:, WhatsApp). */
object CartaoPt:

  private val formato = DateTimeFormatter.ofPattern("dd/MM/yyyy")
  private val formatoHora = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm")
  private val brasilia = ZoneId.of("America/Sao_Paulo")

  def data(i: Instant): String = formato.format(i.atZone(brasilia))
  def dataHora(i: Instant): String = s"${formatoHora.format(i.atZone(brasilia))} (horário de Brasília)"

  def ritmo(speed: chess.Speed): String = speed match
    case chess.Speed.UltraBullet => "UltraBullet"
    case chess.Speed.Bullet => "Bullet"
    case chess.Speed.Blitz => "Blitz"
    case chess.Speed.Rapid => "Rápida"
    case chess.Speed.Classical => "Clássica"
    case chess.Speed.Correspondence => "Por correspondência"

  /** Imagem de link (og:image) de arena e suíço, por ritmo: artes do Daniel, 1200×630, JPEG < 300 KB, em
    * public/logo/og-torneio-*.jpg. O nome é a função, não o texto da arte: trocar a arte = substituir o arquivo.
    */
  def imagemTorneio(speed: chess.Speed): String =
    val nome = speed match
      case chess.Speed.UltraBullet => "ultrabullet"
      case chess.Speed.Bullet => "bullet"
      case chess.Speed.Blitz => "blitz"
      case chess.Speed.Rapid => "rapida"
      case chess.Speed.Classical | chess.Speed.Correspondence => "classico"
    s"logo/og-torneio-$nome.jpg"
  val imagemListaArena = "logo/og-torneio-arena.jpg"
  val imagemListaSuico = "logo/og-torneio-suico.jpg"
  /** Link de desafio ("Desafiar um amigo"), antes de a partida começar. */
  val imagemDuelo = "logo/og-duelo.jpg"

  def modalidade(rated: chess.Rated): String = if rated.yes then "valendo pontos" else "amistosa"

  def quantos(n: Int, um: String, varios: String): String = s"$n ${if n == 1 then um else varios}"

  def jogador(texto: String): String = texto.replace("Stockfish level", "Stockfish nível")
