package lila.web

class RobotsTest extends munit.FunSuite:

  private val grupos = StaticContent.robots.split("\n\n").toList

  test("só os robôs de prévia entram em /game/"):
    assertEquals(grupos.size, 2)
    assert(grupos.head.startsWith("User-agent: *\n"))
    assert(grupos.head.contains("\nDisallow: /game/\n"))
    assert(!grupos(1).contains("/game/"))
    assertEquals(grupos(1).linesIterator.count(_.startsWith("User-agent: ")), 8)

  test("o resto continua fechado para todos"):
    grupos.foreach: g =>
      List("/api/", "/games/export/", "/embed/", "/training/of-player").foreach: p =>
        assert(g.contains(s"\nDisallow: $p\n"), p)
