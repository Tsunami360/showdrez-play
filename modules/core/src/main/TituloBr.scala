package lila.core

import _root_.chess.PlayerTitle
import play.api.i18n.Lang

/* showdrez-play: siglas brasileiras dos títulos, SÓ para exibição na tela e só para quem usa o site em
 * português; nos outros idiomas aparece a sigla internacional.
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

  /* para quando não se sabe quem vai ler (notificações, GIFs) ou o texto fica gravado */
  val padrao: Lang = Lang("pt", "BR")

  /* para API e JSON, que levam sempre a sigla internacional */
  val internacional: Lang = Lang("en", "US")

  def sigla(t: PlayerTitle)(using lang: Lang): String =
    if lang.language == "pt" then siglas.get(t.value).fold(t.value)(_._1) else t.value

  def nome(t: PlayerTitle): String = siglas.get(t.value).fold(PlayerTitle.titleName(t))(_._2)

  /* "MI Fulano", como LightUser.titleName, mas com a sigla de `sigla`. */
  def comNome(u: LightUser)(using Lang): String = u.title.fold(u.name.value)(t => s"${sigla(t)} ${u.name}")
