package lila.ui

import lila.core.SeloTreinador
import lila.core.i18n.{ Translate, tres }

/* showdrez-play: nome e dica do selo de treinador, no idioma de quem está vendo */
object SeloNaTela:

  /* nome do título de xadrez por extenso */
  def nomeDoTitulo(t: chess.PlayerTitle)(using tr: Translate): String =
    val en = chess.PlayerTitle.titleName(t)
    tres(lila.core.TituloBr.nome(t), en, emEspanhol.getOrElse(t.value, en))

  private val emEspanhol = Map(
    "GM" -> "Gran Maestro",
    "IM" -> "Maestro Internacional",
    "FM" -> "Maestro FIDE",
    "CM" -> "Candidato a Maestro",
    "NM" -> "Maestro Nacional",
    "WGM" -> "Gran Maestra Femenina",
    "WIM" -> "Maestra Internacional Femenina",
    "WFM" -> "Maestra FIDE Femenina",
    "WCM" -> "Candidata a Maestra",
    "WNM" -> "Maestra Nacional Femenina"
  )

  extension (s: SeloTreinador)
    def nomeNaTela(using Translate): String = tres(s.nome, s.en, s.es)

    /* dica ao passar o mouse ou tocar (ui/site/src/dicaSelo.ts) */
    def dica(using Translate): String =
      val n = s.nomeNaTela
      tres(s"$n — verificado pelo Showdrez", s"$n — verified by Showdrez", s"$n — verificado por Showdrez")
