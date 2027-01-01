package lila.security

import play.api.i18n.Lang
import scalatags.Text.all.*

import lila.core.config.*
import lila.core.i18n.I18nKey.emails as trans
import lila.mailer.Mailer
import lila.user.{ User, UserRepo }

final class Reopen(
    mailer: lila.mailer.Mailer,
    userRepo: UserRepo,
    routeUrl: RouteUrl,
    tokenerSecret: Secret
)(using Executor, lila.core.i18n.Translator):

  import Mailer.html.*

  def prepare(
      u: UserStr,
      email: EmailAddress,
      closedByMod: User => Fu[Boolean]
  ): FuRaise[(String, String), User] = for
    existing <- userRepo.byEmail(email.normalize)
    _ <- raiseIf(existing.exists(_.enabled.yes)):
      "emailUsed" -> "This email address is already in use by an active account."
    user <- userRepo.byId(u)
    user <- user.raiseIfNone("noUser" -> "No account found with this username.")
    _ <- raiseIf(user.enabled.yes):
      "alreadyActive" -> "Esta conta já está ativa."
    userEmail <- userRepo.currentOrPrevEmail(user.id)
    userEmail <- userEmail.raiseIfNone:
      "noEmail" -> "Essa conta não tem e-mail e não pode ser reaberta."
    _ <- raiseIf(!email.similarTo(userEmail)):
      "differentEmail" -> "Essa conta tem outro endereço de e-mail."
    modClosed <- closedByMod(user)
    _ <- raiseIf(modClosed):
      "nope" -> "Essa conta não pode mais ser reaberta."
    flags <- userRepo.closedFlags(user)
    _ <- raiseIf(flags.exists(_.forever)):
      "nope" -> "Você pediu que essa conta nunca pudesse ser reaberta."
  yield user

  def send(user: User, email: EmailAddress)(using lang: Lang): Funit =
    tokener.make(user.id).flatMap { token =>
      lila.mon.email.send.reopen.increment()
      val url = routeUrl(routes.Account.reopenLogin(token))
      mailer.sendOrFail:
        Mailer.Message(
          to = email,
          subject = lila.core.i18n.tresEm(lang)(
            s"Reabrir a sua conta no Showdrez: ${user.username}",
            s"Reopen your Showdrez account: ${user.username}",
            s"Reabrir tu cuenta en Showdrez: ${user.username}"
          ),
          text = Mailer.txt.addServiceNote(s"""
${trans.passwordReset_clickOrIgnore.txt()}

$url

${trans.common_linkNotWorking.txt()}"""),
          htmlBody = emailMessage(
            p(trans.passwordReset_clickOrIgnore()),
            potentialAction(metaName("Log in"), Mailer.html.url(url)),
            serviceNote
          ).some
        )
    }

  def confirm(token: String): Fu[Option[User]] =
    tokener.read(token).flatMapz(userRepo.disabledById).flatMapz { user =>
      for
        flags <- userRepo.closedFlags(user)
        canReopen = flags.exists(_.forever).not
        _ <- canReopen.so(userRepo.reopen(user.id))
        reopened = canReopen.option(user)
      yield
        if reopened.isDefined
        then lila.common.Bus.pub(lila.core.security.ReopenAccount(user))
        reopened
    }

  private val tokener = StringToken.withLifetime[UserId](tokenerSecret, 20.minutes)
