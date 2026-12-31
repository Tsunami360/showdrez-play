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

  def modalidade(rated: chess.Rated): String = if rated.yes then "valendo pontos" else "amistosa"

  def quantos(n: Int, um: String, varios: String): String = s"$n ${if n == 1 then um else varios}"

  def jogador(texto: String): String = texto.replace("Stockfish level", "Stockfish nível")
