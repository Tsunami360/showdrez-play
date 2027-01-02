package lila.ui

import java.time.YearMonth

import lila.core.EscudoEquipe
import lila.core.i18n.{ Translate, tres }
import lila.ui.ScalatagsTemplate.*

/* showdrez-play: escudo do campeão do mês da equipe, ao lado do nome, no idioma de quem está vendo */
object EscudoNaTela:

  private val pt =
    "janeiro fevereiro março abril maio junho julho agosto setembro outubro novembro dezembro".split(' ')
  private val en =
    "January February March April May June July August September October November December".split(' ')
  private val es =
    "enero febrero marzo abril mayo junio julio agosto septiembre octubre noviembre diciembre".split(' ')

  def mes(m: YearMonth)(using Translate): String =
    val i = m.getMonthValue - 1
    tres(pt(i), en(i), es(i))

  def mesEAno(m: YearMonth)(using Translate): String =
    tres(s"${mes(m)} de ${m.getYear}", s"${mes(m)} ${m.getYear}", s"${mes(m)} de ${m.getYear}")

  def dica(e: EscudoEquipe.Escudo)(using Translate): String =
    tres(
      s"Campeão de ${mes(e.mes)} · ${e.equipe}",
      s"${mes(e.mes)} champion · ${e.equipe}",
      s"Campeón de ${mes(e.mes)} · ${e.equipe}"
    )

  def tag(user: UserId)(using Translate): Option[Frag] =
    EscudoEquipe
      .de(user)
      .map: e =>
        val d = dica(e)
        span(cls := "uescudo", title := d, role := "img", attr("aria-label") := d)

  /* para o navegador (ui/lib/src/view/escudoEquipe.ts): { id: dica } */
  def json(using Translate): Option[String] =
    val todos = EscudoEquipe.todos
    Option.when(todos.nonEmpty):
      play.api.libs.json.Json.stringify:
        play.api.libs.json.JsObject:
          todos.toList.map((u, e) => u.value -> play.api.libs.json.JsString(dica(e)))
