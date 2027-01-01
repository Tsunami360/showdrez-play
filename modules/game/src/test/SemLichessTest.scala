package lila.game

// showdrez-play: nada do servidor pode sair, por padrão, para os domínios do Lichess
class SemLichessTest extends munit.FunSuite:

  test("a configuração padrão não aponta para servidores do Lichess"):
    val conf = scala.io.Source.fromFile(SemLichessTest.raiz.resolve("conf/base.conf").toFile).mkString
    val ativos = conf.linesIterator
      .map(_.takeWhile(_ != '#'))
      .filter("""lichess1?\.(ovh|org|dev)|lichess-asset|projects/lichess""".r.findFirstIn(_).isDefined)
      .filterNot(_.contains("prodDomain"))
      .toList
    assertEquals(ativos, Nil)

object SemLichessTest:
  def raiz = Iterator
    .iterate(java.nio.file.Path.of("").toAbsolutePath)(_.getParent)
    .takeWhile(_ != null)
    .find(p => java.nio.file.Files.exists(p.resolve("conf/base.conf")))
    .get
