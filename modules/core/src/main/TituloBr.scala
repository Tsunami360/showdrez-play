package lila.core

import _root_.chess.PlayerTitle

/* showdrez-play: siglas brasileiras dos títulos, SÓ para exibição na tela.
 * Banco, API, JSON e PGN continuam com os códigos internacionais (GM, IM, WGM...).
 * A mesma tabela existe no navegador em ui/lib/src/view/userLink.ts. */
object TituloBr:

  private val siglas: Map[String, (String, String)] = Map(
    "GM" -> ("GM", "Grande Mestre"),
    "IM" -> ("MI", "Mestre Internacional"),
    "FM" -> ("MF", "Mestre FIDE"),
    "CM" -> ("CM", "Candidato a Mestre"),
    "NM" -> ("MN", "Mestre Nacional"),
    "WGM" -> ("GMF", "Grande Mestre Feminina"),
    "WIM" -> ("MIF", "Mestre Internacional Feminina"),
    "WFM" -> ("MFF", "Mestre FIDE Feminina"),
    "WCM" -> ("WCM", "Candidata a Mestre"),
    "WNM" -> ("MNF", "Mestre Nacional Feminina")
  )

  def sigla(t: PlayerTitle): String = siglas.get(t.value).fold(t.value)(_._1)

  def nome(t: PlayerTitle): String = siglas.get(t.value).fold(PlayerTitle.titleName(t))(_._2)

  /* "MI Fulano", como LightUser.titleName, mas com a sigla brasileira. */
  def comNome(u: LightUser): String = u.title.fold(u.name.value)(t => s"${sigla(t)} ${u.name}")
