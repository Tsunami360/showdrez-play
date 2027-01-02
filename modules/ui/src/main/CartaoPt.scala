package lila.ui

import lila.core.i18n.{ Translate, tres }

import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** showdrez-play: textos dos cartões de compartilhamento (og:, WhatsApp) e das páginas. Prévia de link não
  * informa idioma e sai em português.
  */
object CartaoPt:

  private val formato = DateTimeFormatter.ofPattern("dd/MM/yyyy")
  private val formatoHora = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm")
  private val brasilia = ZoneId.of("America/Sao_Paulo")

  private val formatoEn = DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.ENGLISH)
  private val formatoHoraEn = DateTimeFormatter.ofPattern("MMM d, yyyy 'at' HH:mm", java.util.Locale.ENGLISH)
  private val formatoHoraEs = DateTimeFormatter.ofPattern("dd/MM/yyyy 'a las' HH:mm")

  def data(i: Instant)(using Translate): String =
    val d = i.atZone(brasilia)
    tres(formato.format(d), formatoEn.format(d), formato.format(d))
  def dataHora(i: Instant)(using Translate): String =
    val d = i.atZone(brasilia)
    tres(
      s"${formatoHora.format(d)} (horário de Brasília)",
      s"${formatoHoraEn.format(d)} (Brasília time)",
      s"${formatoHoraEs.format(d)} (hora de Brasilia)"
    )

  def ritmo(speed: chess.Speed)(using Translate): String = speed match
    case chess.Speed.UltraBullet => "UltraBullet"
    case chess.Speed.Bullet => "Bullet"
    case chess.Speed.Blitz => "Blitz"
    case chess.Speed.Rapid => tres("Rápida", "Rapid", "Rápida")
    case chess.Speed.Classical => tres("Clássica", "Classical", "Clásica")
    case chess.Speed.Correspondence => tres("Por correspondência", "Correspondence", "Por correspondencia")

  /** Sem relógio nem prazo por lance, como contra o computador: não é por correspondência. */
  def semRelogio(using Translate): String = tres("Sem relógio", "No clock", "Sin reloj")

  /** Imagem de link (og:image) de arena e suíço, por ritmo: artes do Daniel, 1200×630, JPEG < 300 KB, em
    * public/logo/og-torneio-*.jpg. O nome é a função, não o texto da arte: trocar a arte = substituir o
    * arquivo.
    */
  def imagemTorneio(speed: chess.Speed): String =
    val nome = speed match
      case chess.Speed.UltraBullet => "ultrabullet"
      case chess.Speed.Bullet => "bullet"
      case chess.Speed.Blitz => "blitz"
      case chess.Speed.Rapid => "rapida"
      case chess.Speed.Classical | chess.Speed.Correspondence => "classico"
    s"logo/og-torneio-$nome.jpg"

  /** Torneio de escudo: a arte do escudo do seu ritmo. Ritmo sem arte de escudo usa a do torneio comum. */
  def imagemEscudo(speed: chess.Speed): String = speed match
    case chess.Speed.Bullet => "logo/og-escudo-bullet.jpg"
    case chess.Speed.Blitz => "logo/og-escudo-blitz.jpg"
    case chess.Speed.Rapid => "logo/og-escudo-rapida.jpg"
    case _ => imagemTorneio(speed)

  val imagemListaArena = "logo/og-torneio-arena.jpg"
  val imagemListaSuico = "logo/og-torneio-suico.jpg"

  /** Link de desafio ("Desafiar um amigo"), antes de a partida começar. */
  val imagemDuelo = "logo/og-duelo.jpg"

  def modalidade(rated: chess.Rated)(using Translate): String =
    if rated.yes then tres("valendo pontos", "rated", "por puntos")
    else tres("amistosa", "casual", "amistosa")

  def quantos(n: Int, um: String, varios: String): String = s"$n ${if n == 1 then um else varios}"

  def dias(n: Int)(using Translate) = quantos(n, tres("dia", "day", "día"), tres("dias", "days", "días"))
  def meses(n: Int)(using Translate) =
    quantos(n, tres("mês", "month", "mes"), tres("meses", "months", "meses"))
  def anos(n: Int)(using Translate) = quantos(n, tres("ano", "year", "año"), tres("anos", "years", "años"))
  def minutos(n: Int)(using Translate) =
    quantos(n, tres("minuto", "minute", "minuto"), tres("minutos", "minutes", "minutos"))
  def segundos(n: Int)(using Translate) =
    quantos(n, tres("segundo", "second", "segundo"), tres("segundos", "seconds", "segundos"))
  def jogadores(n: Int)(using Translate) =
    quantos(n, tres("jogador", "player", "jugador"), tres("jogadores", "players", "jugadores"))
  def partidas(n: Int)(using Translate) =
    quantos(n, tres("partida", "game", "partida"), tres("partidas", "games", "partidas"))
  def rodadas(n: Int)(using Translate) =
    quantos(n, tres("rodada", "round", "ronda"), tres("rodadas", "rounds", "rondas"))
  def lances(n: Int)(using Translate) =
    quantos(n, tres("lance", "move", "jugada"), tres("lances", "moves", "jugadas"))

  def jogador(texto: String)(using Translate): String =
    texto.replace("Stockfish level", tres("Stockfish nível", "Stockfish level", "Stockfish nivel"))
