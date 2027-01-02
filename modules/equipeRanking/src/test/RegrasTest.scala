package lila.equipeRanking

import java.time.YearMonth

class RegrasTest extends munit.FunSuite:

  import Regras.*

  private def u(s: String) = UserId(s)
  private val eq = TeamId("e")
  private def t(r: (String, Int, Int, Int)*) =
    TorneioDaEquipe("t", eq, "arena", "T", nowInstant, r.toList.map((a, p, l, g) => Resultado(u(a), p, l, g)))
  private def em(s: String) = java.time.Instant.parse(s)

  test("soma pontos, torneios, vitórias e melhor colocação"):
    val l = classifica(List(t(("a", 10, 1, 5), ("b", 8, 2, 5)), t(("b", 7, 1, 3), ("a", 2, 3, 3))), Set.empty)
    assertEquals(l, List(Linha(u("b"), 2, 15, 1, 1, 8), Linha(u("a"), 2, 12, 1, 1, 8)))

  test("desempate: vitórias, depois menos partidas"):
    val vit = classifica(List(t(("a", 6, 2, 1), ("b", 6, 1, 9))), Set.empty)
    assertEquals(vit.map(_.user.value), List("b", "a"))
    val part = classifica(List(t(("a", 6, 2, 9), ("b", 6, 3, 4))), Set.empty)
    assertEquals(part.map(_.user.value), List("b", "a"))

  test("conta marcada sai e quem vinha atrás sobe"):
    val l = classifica(List(t(("x", 20, 1, 5), ("a", 10, 2, 5), ("b", 8, 3, 5))), Set(u("x")))
    assertEquals(l.map(x => (x.user.value, x.melhor, x.vitorias)), List(("a", 1, 1), ("b", 2, 0)))

  test("o mês vira à meia-noite de Brasília, com 5 minutos de folga"):
    val jan = YearMonth.of(2027, 1)
    assertEquals(mesesAFechar(jan.minusMonths(1), em("2027-02-01T02:59:00Z")), Nil)
    assertEquals(mesesAFechar(jan.minusMonths(1), em("2027-02-01T03:04:00Z")), Nil)
    assertEquals(mesesAFechar(jan.minusMonths(1), em("2027-02-01T03:06:00Z")), List(jan))

  test("servidor parado por dois meses fecha os dois"):
    val dez = YearMonth.of(2026, 12)
    assertEquals(mesesAFechar(dez, em("2027-03-10T12:00:00Z")), List(dez.plusMonths(1), dez.plusMonths(2)))

  test("meio ponto"):
    assertEquals(List(0, 1, 2, 7).map(mostraPontos), List("0", "½", "1", "3½"))
