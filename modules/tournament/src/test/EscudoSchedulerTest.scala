package lila.tournament

import java.time.{ LocalDateTime, YearMonth }

import EscudoScheduler.*
import lila.core.tournament.Status

// showdrez-play: agenda dos escudos mensais
class EscudoSchedulerTest extends munit.FunSuite:

  private def brasilia(s: String): Instant = LocalDateTime.parse(s).atZone(fuso).toInstant

  private val bullet = Grade("bullet", "Bullet", true, 15, "20:00", 60, 60, 0, None)
  private val blitz = Grade("blitz", "Blitz", true, 16, "20:00", 90, 180, 2, None)
  private val rapida = Grade("rapid", "Rápida", true, 17, "20:00", 120, 600, 0, None)
  private val hoje = brasilia("2027-01-01T18:00")

  private def criado(a: Acao): Tournament = a match
    case Acao.Criar(t) => t
    case x => fail(s"esperava Criar, veio $x")
  private def ajustado(a: Acao): Tournament = a match
    case Acao.Ajustar(t) => t
    case x => fail(s"esperava Ajustar, veio $x")

  test("os três de janeiro"):
    val ts = List(bullet, blitz, rapida).map(g => criado(acao(g, Nil, hoje)))
    assertEquals(
      ts.map(t => (t.name, t.startsAt, t.minutes, t.clock.show)),
      List(
        ("Escudo Bullet — Janeiro 2027", java.time.Instant.parse("2027-01-15T23:00:00Z"), 60, "1+0"),
        ("Escudo Blitz — Janeiro 2027", java.time.Instant.parse("2027-01-16T23:00:00Z"), 90, "3+2"),
        ("Escudo Rápida — Janeiro 2027", java.time.Instant.parse("2027-01-17T23:00:00Z"), 120, "10+0")
      )
    )
    assert(ts.forall(t => t.isShield && t.rated.yes && t.berserkable && t.conditions.list.isEmpty))
    assertEquals(
      ts.flatMap(TournamentShield.Category.of),
      List(TournamentShield.Category.Bullet, TournamentShield.Category.Blitz, TournamentShield.Category.Rapid)
    )

  test("já marcado: nada a fazer"):
    val t = criado(acao(bullet, Nil, hoje))
    assertEquals(acao(bullet, List(t), hoje), Acao.Nada)

  test("remarcar mantém o link"):
    val t = criado(acao(bullet, Nil, hoje))
    val g = bullet.copy(meses = Map("2027-01" -> Excecao(20.some, "19:30".some, none)).some)
    val novo = ajustado(acao(g, List(t), hoje))
    assertEquals(novo.id, t.id)
    assertEquals(novo.startsAt, brasilia("2027-01-20T19:30"))

  test("pular um mês leva para o seguinte"):
    val g = bullet.copy(meses = Map("2027-01" -> Excecao(none, none, true.some)).some)
    val t = criado(acao(g, Nil, hoje))
    assertEquals(t.name, "Escudo Bullet — Fevereiro 2027")

  test("depois de jogado, marca o mês seguinte, mesmo que o dia mude para mais tarde"):
    val t = criado(acao(bullet, Nil, hoje)).copy(status = Status.finished)
    val prox = criado(acao(bullet.copy(dia = 25), List(t), brasilia("2027-01-16T10:00")))
    assertEquals(prox.startsAt, brasilia("2027-02-25T20:00"))

  test("em andamento: marca o próximo sem mexer no atual"):
    val t = criado(acao(bullet, Nil, hoje)).copy(status = Status.started)
    val prox = criado(acao(bullet, List(t), brasilia("2027-01-15T20:10")))
    assertEquals(mesDe(prox.startsAt), YearMonth.of(2027, 2))

  test("prestes a começar não é alterado"):
    val t = criado(acao(bullet, Nil, hoje))
    assertEquals(acao(bullet.copy(dia = 20), List(t), brasilia("2027-01-15T19:59")), Acao.Nada)
    assertEquals(acao(bullet, List(t), brasilia("2027-01-15T20:01")), Acao.Nada)

  test("dia 31 em fevereiro vira 28 e a virada do ano funciona"):
    assertEquals(bullet.copy(dia = 31).quando(YearMonth.of(2027, 2)), brasilia("2027-02-28T20:00").some)
    val t = criado(acao(bullet, Nil, brasilia("2027-12-20T10:00")))
    assertEquals(t.name, "Escudo Bullet — Janeiro 2028")

  test("grade errada não cria nada"):
    List(bullet.copy(limite = 300), bullet.copy(hora = "8 da noite"), bullet.copy(_id = "xadrez")).foreach:
      g => assert(acao(g, Nil, hoje).isInstanceOf[Acao.Invalida])

  test("nome e textos do escudo em inglês e espanhol"):
    def em(l: String)(f: lila.core.i18n.Translate ?=> String) =
      f(using lila.core.i18n.Translate(null, play.api.i18n.Lang(l)))
    val t = criado(acao(rapida, Nil, hoje))
    assertEquals(em("pt-BR")(EscudoTextos.nome(t.name)), t.name)
    assertEquals(em("en-US")(EscudoTextos.nome(t.name)), "Rapid Shield — January 2027")
    assertEquals(em("es-ES")(EscudoTextos.nome(t.name)), "Escudo Rápida — Enero 2027")
    assertEquals(em("fr-FR")(EscudoTextos.chamada(t.spotlight.get.headline)), "Battle for the Rapid Shield")
    assert(em("es-ES")(EscudoTextos.descricao(t.description.get)).startsWith("El Escudo Rápida es único."))
    nomesMes.foreach: mes =>
      assertNotEquals(
        em("en-US")(EscudoTextos.nome(s"Escudo Bullet — $mes 2027")),
        s"Escudo Bullet — $mes 2027"
      )
