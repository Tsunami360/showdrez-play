package lila.title

import org.apache.pekko.stream.Materializer
import org.apache.pekko.util.ByteString
import reactivemongo.api.bson.*
import scalalib.ThreadLocalRandom

import lila.core.id.{ ImageId, TitleRequestId }
import lila.db.dsl.{ *, given }
import lila.memo.PicfitApi

/* showdrez-play: as fotos do pedido de título (documento e diploma) ficam no MongoDB,
 * na coleção title_image, e não no picfit. Só o dono do pedido e quem aprova títulos
 * conseguem abri-las (rota protegida em TitleVerify.imageShow). São apagadas quando o
 * pedido é aprovado, recusado ou cancelado, e uma varredura periódica apaga o que sobrar. */
final class TitleImageStore(coll: Coll)(using Executor, Materializer):
  import TitleImageStore.Stored

  private val validTypes = Set("image/jpeg", "image/png", "image/webp")
  private val maxBytes = PicfitApi.uploadMaxMb * 1024 * 1024

  def save(reqId: TitleRequestId, userId: UserId, tag: String, file: PicfitApi.FilePart): Fu[ImageId] =
    file.contentType.filter(validTypes.contains) match
      case None => fufail(lila.core.lilaism.LilaInvalid("A imagem precisa ser JPG, PNG ou WEBP."))
      case Some(_) if file.fileSize > maxBytes =>
        fufail(lila.core.lilaism.LilaInvalid(s"A imagem passa de ${PicfitApi.uploadMaxMb} MB."))
      case Some(contentType) =>
        for
          bytes <- file.ref.source.runFold(ByteString.empty)(_ ++ _)
          id = ImageId(s"tr-${ThreadLocalRandom.nextString(16)}")
          _ <- coll.insert.one(
            bdoc(
              "_id" -> id.value,
              "req" -> reqId.value,
              "tag" -> tag,
              "user" -> userId.value,
              "ct" -> contentType,
              "size" -> bytes.length,
              "at" -> nowInstant,
              "data" -> BSONBinary(bytes.toArray, Subtype.GenericBinarySubtype)
            )
          )
        yield id

  def get(id: ImageId): Fu[Option[Stored]] =
    coll
      .one[Bdoc](bdoc("_id" -> id.value))
      .map:
        _.flatMap: doc =>
          for
            ct <- doc.getAsOpt[String]("ct")
            bin <- doc.getAsOpt[BSONBinary]("data")
          yield Stored(ct, ByteString(bin.byteArray))

  def delete(id: ImageId): Funit = coll.delete.one(bdoc("_id" -> id.value)).void

  def deleteByRequest(reqId: TitleRequestId): Funit = coll.delete.one(bdoc("req" -> reqId.value)).void

  def deleteByUser(userId: UserId): Funit = coll.delete.one(bdoc("user" -> userId.value)).void

  /* (id da foto, id do pedido, quando foi enviada), sem os bytes */
  def listAll: Fu[List[(String, String, Instant)]] =
    coll
      .find(bdoc(), bdoc("req" -> true, "at" -> true).some)
      .cursor[Bdoc]()
      .list(1000)
      .map:
        _.flatMap: doc =>
          for
            id <- doc.getAsOpt[String]("_id")
            req <- doc.getAsOpt[String]("req")
            at <- doc.getAsOpt[Instant]("at")
          yield (id, req, at)

object TitleImageStore:
  case class Stored(contentType: String, bytes: ByteString)
