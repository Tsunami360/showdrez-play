package lila.common

// showdrez-play: o gerador de GIF é nosso (showdrez/gif) e só existe na rede interna do servidor.
object GifProprio:

  // o que o gerador sabe desenhar; qualquer outro vira o padrão do site (roxo e cburnett)
  private val tabuleiros = Set(
    "blue blue2 blue3 blue-marble canvas brown wood wood2 wood3 wood4 maple maple2 marble grey metal olive",
    "newspaper horsey green green-plastic ic leather pink purple purple-diag"
  ).flatMap(_.split(' '))

  private val pecas = Set(
    "alpha anarcandy caliente california cardinal cburnett celtic chess7 chessnut companion cooke disguised",
    "dubrovny fantasy firi fresca gioco governor horsey icpieces kiwen-suwi kosal leipzig letter maestro merida",
    "monarchy mpchess papercut pirouetti pixel reillycraig rhosgfx riohacha shapes spatial staunty tatiana totoy xkcd"
  ).flatMap(_.split(' '))

  def tabuleiro(nome: String): String = if tabuleiros(nome) then nome else "purple"
  def peca(nome: String): String = if pecas(nome) then nome else "cburnett"

  // a guarda de GIFs prontos (nginx) reconhece o pedido repetido por esta chave
  val cabecalhoChave = "X-Gif-Chave"
  def chave(corpo: String): String =
    java.security.MessageDigest
      .getInstance("SHA-256")
      .digest(corpo.getBytes("UTF-8"))
      .map(b => f"${b & 0xff}%02x")
      .mkString
