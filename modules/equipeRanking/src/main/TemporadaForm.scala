package lila.equipeRanking

import play.api.data.*
import play.api.data.Forms.*

import java.time.LocalDate

import lila.common.Form.{ cleanNonEmptyText, cleanText }
import lila.core.i18n.{ Translate, tres }

object TemporadaForm:

  val maxEtapas = 40

  case class EtapaEditada(id: String, nome: Option[String])
  case class Dados(
      nome: String,
      de: LocalDate,
      ate: LocalDate,
      etapas: List[EtapaEditada],
      novas: Option[String]
  ):
    def nomesNovos: List[String] =
      novas.so(_.linesIterator.map(_.trim.take(40)).filter(_.nonEmpty).toList.distinct.take(maxEtapas))

  def form(using Translate): Form[Dados] = Form(
    mapping(
      "nome" -> cleanText(minLength = 3, maxLength = 40),
      "de" -> localDate,
      "ate" -> localDate,
      "etapas" -> list(
        mapping("id" -> text(maxLength = 10), "nome" -> optional(cleanNonEmptyText(maxLength = 40)))(
          EtapaEditada.apply
        )(e => Some(e.id -> e.nome))
      ),
      "novas" -> optional(cleanNonEmptyText(maxLength = 2000))
    )(Dados.apply)(d => Some((d.nome, d.de, d.ate, d.etapas, d.novas)))
      .verifying(
        tres(
          "O fim precisa ser depois do começo.",
          "The end must come after the start.",
          "El final debe ser posterior al inicio."
        ),
        d => !d.ate.isBefore(d.de)
      )
      .verifying(
        tres("O fim já passou.", "The end date is in the past.", "La fecha final ya pasó."),
        d => !d.ate.isBefore(Regras.hoje(nowInstant))
      )
  )

  def de(t: Temporada)(using Translate): Form[Dados] =
    form.fill(Dados(t.nome, t.inicio, t.fim, t.etapas.map(e => EtapaEditada(e.id, e.nome.some)), none))
