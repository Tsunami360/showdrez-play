package lila.app
package showdrez

// showdrez-play: selo "CNE verificada" (Carteira Nacional do Enxadrista, do Chess ID Brasil) e a faixa do
// organizador nos torneios. Código próprio do Showdrez Play (AGPL-3.0, como o resto do fork).
//
// CNE: a pessoa cola o link do QR da carteirinha (chessid.com.br/v/{registro}?ed=AAAA&t=TOKEN). Só o
// SERVIDOR consulta GET {api}/api/verificar/{registro}?ed=AAAA&t=TOKEN; vale só com o token (qr: true) e
// situação "valida". Gravamos registro, edição e data. Nome, estado e federação vêm na resposta e NÃO são
// guardados. A VALIDADE é a do Chess ID: o Play reconfere cada selo uma vez por dia pela consulta pública
// (só o número e a edição, sem token) e o selo some quando o Chess ID deixa de dizer "valida" (ex.: a edição
// 2026 vale até 31/03/2027, decisão do Chess ID de 31/12/2026). Sem resposta clara, o selo fica como está.

import play.api.libs.json.*
import play.api.libs.ws.JsonBodyReadables.*
import play.api.libs.ws.StandaloneWSClient
import reactivemongo.api.bson.*

import java.net.URI
import java.time.{ LocalDate, ZoneId }
import java.util.concurrent.ConcurrentHashMap
import scala.jdk.CollectionConverters.*

import lila.core.net.IpAddress
import lila.db.dsl.{ *, given }

case class CneSelo(registro: String, edicao: Int, verificadoEm: Instant, valida: Boolean, conferidoEm: Instant):
  def vigente: Boolean = valida
  // Página pública de verificação do Chess ID, SEM o token: só o nome abreviado aparece lá.
  def link(api: String): String = s"$api/v/$registro?ed=$edicao"

object ShowdrezCne:
  private val brasilia = ZoneId.of("America/Sao_Paulo")
  def anoBrasilia: Int = LocalDate.now(brasilia).getYear

  case class Link(registro: String, edicao: Int, token: String)
  case class Organizador(nome: String, logo: Option[String], link: Option[String])

  private val Registro = """(?i)^(BR-\d{6}-\d|\d{1,9})$""".r
  private val Ano = """^(\d{4})$""".r
  private val Token = """^[A-Za-z0-9._~+/=-]{8,2048}$""".r

  // Lê o link do QR. Aceita chessid.com.br ou www.chessid.com.br (e o host da api configurada, para teste).
  def lerLink(texto: String, hostsAceitos: Set[String]): Either[String, Link] =
    val bruto = texto.trim
    val semEsquema = if bruto.startsWith("http") then bruto else s"https://$bruto"
    scala.util
      .Try(URI(semEsquema))
      .toOption
      .filter(u => Option(u.getHost).exists(h => hostsAceitos(h.toLowerCase)))
      .toRight("Esse link não é do Chess ID (chessid.com.br).")
      .flatMap: uri =>
        val partes = Option(uri.getRawPath).getOrElse("").split('/').filter(_.nonEmpty).toList
        val query = Option(uri.getRawQuery)
          .getOrElse("")
          .split('&')
          .flatMap: kv =>
            kv.split("=", 2) match
              case Array(k, v) => Some(k -> java.net.URLDecoder.decode(v, "UTF-8"))
              case _ => None
          .toMap
        partes match
          case "v" :: reg :: Nil if Registro.matches(reg) =>
            query.get("t").filter(Token.matches) match
              case None =>
                Left(
                  "O link precisa ser o do QR code da carteirinha (com o código de segurança). Só o número não basta."
                )
              case Some(t) =>
                val ano = query.get("ed").collect { case Ano(a) => a.toInt }.getOrElse(anoBrasilia)
                Right(Link(reg.toUpperCase, ano, t))
          case _ => Left("Não reconheci o link. Cole o endereço que abre ao ler o QR code da carteirinha.")

  // Decide pela resposta da API. aceitarTeste: só no ambiente de teste (CNE de teste tem valida=false).
  def decidir(json: JsValue, aceitarTeste: Boolean): Either[String, (String, Int)] =
    val situacao = (json \ "situacao").asOpt[String]
    val qr = (json \ "qr").asOpt[Boolean].contains(true)
    val valida = (json \ "valida").asOpt[Boolean].contains(true)
    val teste = (json \ "teste").asOpt[Boolean].contains(true)
    val registro = (json \ "registro").asOpt[String]
    val edicao = (json \ "edicao").asOpt[Int]
    (registro, edicao) match
      case _ if !(json \ "ok").asOpt[Boolean].contains(true) => Left("O Chess ID não confirmou essa CNE.")
      case _ if !qr => Left("O código de segurança do QR não foi aceito pelo Chess ID.")
      case _ if situacao.contains("vencida") => Left("Essa CNE está vencida. Renove no Chess ID e tente de novo.")
      case _ if situacao.contains("inexistente") => Left("O Chess ID não encontrou essa CNE.")
      case _ if !situacao.contains("valida") => Left("Essa CNE não está válida no Chess ID.")
      case _ if !valida && !(teste && aceitarTeste) => Left("Essa CNE não pode ser usada para o selo.")
      case (Some(r), Some(e)) => Right(r -> e)
      case _ => Left("Resposta inesperada do Chess ID.")

final class ShowdrezCneApi(cneColl: Coll, orgColl: Coll, config: play.api.Configuration)(using
    ws: StandaloneWSClient,
    ec: Executor,
    rl: lila.core.config.RateLimit,
    scheduler: Scheduler
):
  import ShowdrezCne.*

  val api: String = config.getOptional[String]("showdrez.cne.api").getOrElse("https://chessid.com.br")
  private val aceitarTeste = config.getOptional[Boolean]("showdrez.cne.aceitar_teste").getOrElse(false)
  val organizadorLigado: Boolean =
    config.getOptional[Boolean]("showdrez.organizador.enabled").getOrElse(false)

  private val hostsAceitos: Set[String] =
    Set("chessid.com.br", "www.chessid.com.br") ++ scala.util.Try(URI(api).getHost.toLowerCase).toOption

  // ---- selos em memória (poucos; carregados na partida e mantidos a cada gravação) ----
  private val selos = ConcurrentHashMap[UserId, CneSelo]()

  private given BSONDocumentReader[CneSelo] = BSONDocumentReader.option[CneSelo]: d =>
    for
      registro <- d.getAsOpt[String]("registro")
      edicao <- d.getAsOpt[Int]("edicao")
      em <- d.getAsOpt[Instant]("verificadoEm")
    yield CneSelo(
      registro,
      edicao,
      em,
      valida = d.getAsOpt[Boolean]("valida").getOrElse(true),
      conferidoEm = d.getAsOpt[Instant]("conferidoEm").getOrElse(em)
    )

  cneColl
    .list[Bdoc](emptyBdoc)
    .foreach:
      _.foreach: d =>
        for
          id <- d.getAsOpt[UserId]("_id")
          s <- d.asOpt[CneSelo]
        do selos.put(id, s)

  def selo(u: UserId): Option[CneSelo] = Option(selos.get(u))
  def seloVigente(u: UserId): Option[CneSelo] = selo(u).filter(_.vigente)

  private val porConta = lila.memo.RateLimit[UserId](credits = 5, duration = 1.hour, limiterKey = "showdrez.cne.user")
  private val porIp = lila.memo.RateLimit[IpAddress](credits = 20, duration = 1.hour, limiterKey = "showdrez.cne.ip")
  private val muitas = fuccess(Left("Muitas tentativas. Espere uma hora e tente de novo."))

  def verificar(user: UserId, ip: IpAddress, texto: String): Fu[Either[String, CneSelo]] =
    lerLink(texto, hostsAceitos) match
      case Left(e) => fuccess(Left(e))
      case Right(link) =>
        porConta(user, muitas):
          porIp(ip, muitas):
            consultar(link).flatMap:
              case Left(e) => fuccess(Left(e))
              case Right((registro, edicao)) => gravar(user, registro, edicao)

  private def consultar(link: Link): Fu[Either[String, (String, Int)]] =
    ws.url(s"$api/api/verificar/${java.net.URLEncoder.encode(link.registro, "UTF-8")}")
      .withQueryStringParameters("ed" -> link.edicao.toString, "t" -> link.token)
      .withRequestTimeout(8.seconds)
      .withFollowRedirects(false)
      .get()
      .map: res =>
        res.status match
          case 200 => decidir(res.body[JsValue], aceitarTeste)
          case 422 => Left("O código de segurança do QR não confere. Use o link do QR da carteirinha atual.")
          case 400 => Left("Número de registro inválido.")
          case 429 => Left("O Chess ID pediu para esperar. Tente de novo em alguns minutos.")
          case s =>
            logger.warn(s"verificar CNE: HTTP $s")
            Left("Não consegui falar com o Chess ID agora. Tente de novo mais tarde.")
      .recover { case e: Exception =>
        logger.warn(s"verificar CNE: ${e.getClass.getSimpleName}")
        Left("Não consegui falar com o Chess ID agora. Tente de novo mais tarde.")
      }

  private def gravar(user: UserId, registro: String, edicao: Int): Fu[Either[String, CneSelo]] =
    cneColl
      .one[Bdoc](bdoc("registro" -> registro, "_id" -> neq(user)))
      .flatMap:
        case Some(_) => fuccess(Left("Essa CNE já está ligada a outra conta do Showdrez Play."))
        case None =>
          val agora = nowInstant
          val s = CneSelo(registro, edicao, agora, valida = true, conferidoEm = agora)
          cneColl.update
            .one(
              bdoc("_id" -> user),
              bdoc(
                "registro" -> registro,
                "edicao" -> edicao,
                "verificadoEm" -> agora,
                "valida" -> true,
                "conferidoEm" -> agora
              ),
              upsert = true
            )
            .map: _ =>
              selos.put(user, s)
              Right(s)
            .recover:
              case e: reactivemongo.api.commands.WriteResult if lila.db.isDuplicateKey(e) =>
                Left("Essa CNE já está ligada a outra conta do Showdrez Play.")

  // ---- reconferência diária no Chess ID (consulta pública: número + edição, sem token) ----
  private val reconferirACada = config.getOptional[FiniteDuration]("showdrez.cne.reconferir_a_cada").getOrElse(1.hour)
  private val reconferirDepois = config.getOptional[FiniteDuration]("showdrez.cne.reconferir_depois").getOrElse(20.hours)
  // O Chess ID limita a consulta pelo número a 30 por 10 min e 200 por dia por IP: no máximo 25 por rodada.
  private val porRodada = 25

  scheduler.scheduleWithFixedDelay(reconferirACada, reconferirACada): () =>
    reconferirTodos()

  def reconferirTodos(): Funit =
    val limite = nowInstant.minusMillis(reconferirDepois.toMillis)
    val fila = selos.asScala.toList.filter(_._2.conferidoEm.isBefore(limite)).sortBy(_._2.conferidoEm).take(porRodada)
    fila.foldLeft(fuccess(true)): (antes, par) =>
      antes.flatMap: seguir =>
        if !seguir then fuccess(false) else reconferir(par._1, par._2)
    .void

  // true para continuar a rodada; false se o Chess ID pediu para esperar (429)
  private def reconferir(user: UserId, s: CneSelo): Fu[Boolean] =
    ws.url(s"$api/api/verificar/${java.net.URLEncoder.encode(s.registro, "UTF-8")}")
      .withQueryStringParameters("ed" -> s.edicao.toString)
      .withRequestTimeout(8.seconds)
      .withFollowRedirects(false)
      .get()
      .flatMap: res =>
        if res.status == 429 then fuccess(false)
        else
          val situacao = (res.status == 200).so((res.body[JsValue] \ "situacao").asOpt[String])
          situacao match
            case None => fuccess(true) // resposta sem situação: não muda nada
            case Some(sit) =>
              val valida = sit == "valida"
              val agora = nowInstant
              if valida != s.valida then logger.info(s"selo de $user: ${s.edicao} agora ${if valida then "válido" else sit}")
              cneColl.update
                .one(bdoc("_id" -> user), bdoc("$set" -> bdoc("valida" -> valida, "conferidoEm" -> agora)))
                .map: _ =>
                  Option(selos.get(user)).filter(_.registro == s.registro).foreach: atual =>
                    selos.put(user, atual.copy(valida = valida, conferidoEm = agora))
                  true
      .recover { case e: Exception =>
        logger.warn(s"reconferir CNE: ${e.getClass.getSimpleName}")
        true
      }

  def remover(user: UserId): Funit =
    cneColl.delete.one(bdoc("_id" -> user)).map(_ => selos.remove(user)).void

  // ---- faixa do organizador (estrutura; só aparece com showdrez.organizador.enabled = true) ----
  private val organizadores = ConcurrentHashMap[String, Organizador]()

  if organizadorLigado then
    orgColl
      .list[Bdoc](emptyBdoc)
      .foreach:
        _.foreach: d =>
          for
            id <- d.getAsOpt[String]("_id")
            nome <- d.getAsOpt[String]("nome")
          do organizadores.put(id, Organizador(nome, d.getAsOpt[String]("logo"), d.getAsOpt[String]("link")))

  def organizador(chave: String): Option[Organizador] =
    organizadorLigado.so(Option(organizadores.get(chave)))

  private def https(s: String): Option[String] =
    Option(s.trim).filter(_.nonEmpty).filter(x => x.startsWith("https://") && x.length <= 500)

  def gravarOrganizador(chave: String, nome: String, logo: String, link: String): Funit =
    val n = nome.trim.take(80)
    if n.isEmpty then orgColl.delete.one(bdoc("_id" -> chave)).map(_ => organizadores.remove(chave)).void
    else
      val o = Organizador(n, https(logo), https(link))
      orgColl.update
        .one(bdoc("_id" -> chave), bdoc("nome" -> o.nome, "logo" -> o.logo, "link" -> o.link), upsert = true)
        .map(_ => organizadores.put(chave, o))
        .void

  private val logger = lila.log("showdrez.cne")
