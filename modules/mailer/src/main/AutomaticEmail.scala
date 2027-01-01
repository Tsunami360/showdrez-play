package lila.mailer

import play.api.i18n.Lang
import scalatags.Text.all.*

import lila.core.config.RouteUrl
import lila.core.i18n.I18nKey.emails as trans
import lila.core.i18n.{ Translator, tresEm }
import lila.core.lilaism.LilaException
import lila.core.misc.mailer.CorrespondenceOpponent
import lila.core.msg.SystemMsg

final class AutomaticEmail(
    userApi: lila.core.user.UserApi,
    mailer: Mailer,
    routeUrl: RouteUrl,
    lightUser: lila.core.user.LightUserApi
)(using Executor)(using translator: Translator):

  import Mailer.html.*

  private def regards(lang: Lang) = tresEm(lang)(
    """Um abraço,

Equipe Showdrez""",
    """Regards,

The Showdrez team""",
    """Un abrazo,

El equipo de Showdrez"""
  )

  def welcomeEmail(user: User, email: EmailAddress)(using Lang): Funit =
    mailer.canSend.so:
      lila.mon.email.send.welcome.increment()
      val profileUrl = routeUrl(routes.User.show(user.username))
      val editUrl = routeUrl(routes.Account.profile)
      mailer.sendOrSkip:
        Mailer.Message(
          to = email,
          subject = trans.welcome_subject.txt(user.username),
          text = Mailer.txt.addServiceNote(trans.welcome_text.txt(profileUrl, editUrl)),
          htmlBody = standardEmail(
            trans.welcome_text.txt(profileUrl, editUrl)
          ).some
        )

  // showdrez-play: nenhuma mensagem automática de boas-vindas (a conversa com
  // "lichess" não aparece para quem acabou de se cadastrar).
  def welcomePM(user: User): Funit = funit

  def emailAlreadyInUse(email: EmailAddress): Funit =
    given Lang = lila.core.i18n.ptBrLang
    mailer.canSend.so:
      mailer.sendOrSkip:
        val text = """Não é possível criar uma conta nova com este endereço de e-mail.
  Se você já tem uma conta com este e-mail, tente entrar com ela ou redefina a senha, se esqueceu."""
        Mailer.Message(
          to = email,
          subject = "Não foi possível confirmar a sua nova conta no Showdrez",
          text = text,
          htmlBody = standardEmail(text).some
        )

  def alreadyConfirmed(email: EmailAddress): Funit =
    given Lang = lila.core.i18n.ptBrLang
    mailer.canSend.so:
      mailer.sendOrSkip:
        val text =
          """A sua nova conta no Showdrez já foi confirmada. É só entrar e começar a jogar."""
        Mailer.Message(
          to = email,
          subject = "A sua conta está confirmada e pronta para usar",
          text = text,
          htmlBody = standardEmail(text).some
        )

  def onTitleSet(username: UserStr, title: chess.PlayerTitle): Funit = {
    for
      user <- userApi.byId(username).orFail(s"No such user $username")
      emailOption <- userApi.email(user.id)
      body = alsoSendAsPrivateMessage(user): lang =>
        tresEm(lang)(
          s"""Olá,

O seu título de ${lila.core.TituloBr.nome(title)} (${lila.core.TituloBr.sigla(
              title
            )}) foi confirmado no Showdrez.
Ele já aparece no seu perfil: ${routeUrl(routes.User.show(user.username))}.

${regards(lang)}
""",
          s"""Hello,

Your ${chess.PlayerTitle.titleName(title)} title (${title.value}) has been confirmed on Showdrez.
It is now visible on your profile: ${routeUrl(routes.User.show(user.username))}.

${regards(lang)}
""",
          s"""Hola,

Tu título ${title.value} (${chess.PlayerTitle.titleName(title)}) fue confirmado en Showdrez.
Ya aparece en tu perfil: ${routeUrl(routes.User.show(user.username))}.

${regards(lang)}
"""
        )
      _ <- emailOption.so { email =>
        given lang: Lang = userLang(user)
        mailer.sendOrSkip:
          Mailer.Message(
            to = email,
            subject = tresEm(lang)(
              s"Título de ${lila.core.TituloBr.nome(title)} confirmado no Showdrez",
              s"${chess.PlayerTitle.titleName(title)} title confirmed on Showdrez",
              s"Título ${title.value} confirmado en Showdrez"
            ),
            text = Mailer.txt.addServiceNote(body),
            htmlBody = standardEmail(body).some
          )
      }
    yield ()
  }.recover { case e: LilaException =>
    logger.info(e.message)
  }

  def onBecomeCoach(user: User): Funit =
    sendAsPrivateMessageAndEmail(user)(
      subject = lang =>
        tresEm(lang)(
          "Perfil de treinador liberado no Showdrez",
          "Coach profile unlocked on Showdrez",
          "Perfil de entrenador habilitado en Showdrez"
        ),
      body = lang =>
        tresEm(lang)(
          s"""Olá,

É um prazer receber você como treinador(a) no Showdrez.
O seu perfil de treinador(a) está em ${routeUrl(routes.Coach.edit)}.

${regards(lang)}
""",
          s"""Hello,

It is our pleasure to welcome you as a Showdrez coach.
Your coach profile awaits you at ${routeUrl(routes.Coach.edit)}.

${regards(lang)}
""",
          s"""Hola,

Es un placer recibirte como entrenador(a) en Showdrez.
Tu perfil de entrenador(a) está en ${routeUrl(routes.Coach.edit)}.

${regards(lang)}
"""
        )
    )

  def onFishnetKey(userId: UserId, key: String): Funit =
    sendAsPrivateMessageAndEmail(userId)(
      subject = lang =>
        tresEm(lang)(
          "A sua chave particular do fishnet",
          "Your private fishnet key",
          "Tu clave privada de fishnet"
        ),
      body = lang =>
        tresEm(lang)(
          s"""Olá,

Esta mensagem traz a sua chave particular do fishnet. Trate-a como uma senha. Você pode usar a mesma chave em várias máquinas, até ao mesmo tempo, mas não a compartilhe com ninguém.

Muito obrigado pela ajuda! Com ela, mais jogadores terão análises rápidas das suas partidas.

A sua chave é:

$key

${regards(lang)}
""",
          s"""Hello,

This message contains your private fishnet key. Please treat it like a password. You can use the same key on multiple machines (even at the same time), but you should not share it with anyone.

Thank you very much for your help! Thanks to you, chess lovers all around the world will enjoy swift and powerful analysis for their games.

Your key is:

$key

${regards(lang)}
""",
          s"""Hola,

Este mensaje contiene tu clave privada de fishnet. Trátala como una contraseña. Puedes usar la misma clave en varias máquinas, incluso al mismo tiempo, pero no la compartas con nadie.

¡Muchas gracias por la ayuda! Con ella, más jugadores tendrán análisis rápidos de sus partidas.

Tu clave es:

$key

${regards(lang)}
"""
        )
    )

  def onAppealReply(user: User): Funit =
    val url = routeUrl(routes.Appeal.home)
    sendAsPrivateMessageAndEmail(user)(
      subject = lang =>
        tresEm(lang)(
          "Resposta ao seu recurso no Showdrez",
          "Appeal response on Showdrez",
          "Respuesta a tu apelación en Showdrez"
        ),
      body = lang =>
        tresEm(lang)(
          s"""Olá,

A moderação respondeu ao seu recurso. Para ver a resposta, acesse: $url

${regards(lang)}
""",
          s"""Hello,

Your appeal has received a response from the moderation team. To see it, visit: $url

${regards(lang)}
""",
          s"""Hola,

La moderación respondió a tu apelación. Para ver la respuesta, entra en: $url

${regards(lang)}
"""
        )
    )

  def delete(user: User): Funit =
    given lang: Lang = userLang(user)
    val body =
      tresEm(lang)(
        s"""Olá,

Conforme o seu pedido, a conta "${user.username}" do Showdrez será excluída em 7 dias.

${regards(lang)}
""",
        s"""Hello,

Following your request, the Showdrez account "${user.username}" will be deleted in 7 days.

${regards(lang)}
""",
        s"""Hola,

Según lo solicitado, la cuenta "${user.username}" de Showdrez se eliminará en 7 días.

${regards(lang)}
"""
      )
    userApi.emailOrPrevious(user.id).flatMapz { email =>
      mailer.sendOrSkip:
        Mailer.Message(
          to = email,
          subject = tresEm(lang)(
            "Exclusão da sua conta no Showdrez",
            "Showdrez account deletion",
            "Eliminación de tu cuenta en Showdrez"
          ),
          text = Mailer.txt.addServiceNote(body),
          htmlBody = standardEmail(body).some
        )
    }

  def onPatronNew(userId: UserId): Funit =
    userApi
      .byId(userId)
      .map:
        _.foreach: user =>
          alsoSendAsPrivateMessage(user)(
            body = lang =>
              tresEm(lang)(
                s"""Obrigado por apoiar o Showdrez!

O seu apoio ajuda a manter o site no ar. Como agradecimento, a sua conta agora tem as asas de apoiador.""",
                s"""Thank you for supporting Showdrez!

Your support helps keep the site running. As a small token of our thanks, your account now has the awesome Patron wings!""",
                s"""¡Gracias por apoyar a Showdrez!

Tu apoyo ayuda a mantener el sitio en línea. Como agradecimiento, tu cuenta ahora tiene las alas de mecenas."""
              )
          )

  def onPatronStop(userId: UserId): Funit =
    userApi
      .byId(userId)
      .map:
        _.foreach: user =>
          alsoSendAsPrivateMessage(user)(
            body = lang =>
              tresEm(lang)(
                s"""Fim do apoio ao Showdrez

Obrigado pelo seu apoio no último mês.""",
                s"""End of Showdrez Patron support

Thank you for your support over the last month.""",
                s"""Fin del apoyo a Showdrez

Gracias por tu apoyo durante el último mes."""
              )
          )

  def onPatronGift(from: UserId, to: UserId, lifetime: Boolean): Funit =
    userApi
      .pair(from, to)
      .map:
        _.foreach: (from, to) =>
          def wings(lang: Lang) =
            if lifetime then
              tresEm(lang)(
                "asas de apoiador vitalício",
                "Lifetime Patron wings",
                "alas de mecenas vitalicias"
              )
            else
              tresEm(lang)(
                "asas de apoiador por um mês",
                "Patron wings for one month",
                "alas de mecenas por un mes"
              )
          alsoSendAsPrivateMessage(from): lang =>
            tresEm(lang)(
              s"""Você deu a @${to.username} ${wings(lang)}. Muito obrigado!""",
              s"""You gift @${to.username} the ${wings(lang)}. Thank you so much!""",
              s"""Le regalaste a @${to.username} ${wings(lang)}. ¡Muchas gracias!"""
            )
          alsoSendAsPrivateMessage(to): lang =>
            tresEm(lang)(
              s"""@${from.username} deu a você ${wings(lang)}!""",
              s"""@${from.username} gifts you the ${wings(lang)}!""",
              s"""¡@${from.username} te regaló ${wings(lang)}!"""
            )

  def onPatronFree(dest: User): Unit =
    alsoSendAsPrivateMessage(dest)(
      body = lang =>
        tresEm(lang)(
          s"""Obrigado por participar da nossa comunidade!
Como agradecimento, você ganhou asas de apoiador por um mês.""",
          s"""Thank you for being part of our community!
As a token of our appreciation, you have received Patron wings for one month.""",
          s"""¡Gracias por participar en nuestra comunidad!
Como agradecimiento, recibiste alas de mecenas por un mes."""
        )
    )

  private[mailer] def dailyCorrespondenceNotice(
      userId: UserId,
      opponents: List[CorrespondenceOpponent]
  ): Funit =
    userApi.withEmails(userId).flatMapz { userWithEmail =>
      lightUser.preloadMany(opponents.flatMap(_.opponentId)) >>
        userWithEmail.emails.current
          .filterNot(_.isNoReply)
          .so: email =>
            given lang: Lang = userLang(userWithEmail.user)
            val hello =
              tresEm(lang)(
                "Olá! Obrigado por jogar xadrez por correspondência no Showdrez.",
                "Hello and thank you for playing correspondence chess on Showdrez!",
                "¡Hola! Gracias por jugar ajedrez por correspondencia en Showdrez."
              )
            val disableSettingNotice =
              tresEm(lang)(
                "Você recebe este e-mail porque ativou o aviso de partidas por correspondência. Para desativar, acesse as suas configurações:",
                "You are receiving this email because you have correspondence email notification turned on. You can turn it off in your settings:",
                "Recibes este correo porque activaste el aviso de partidas por correspondencia. Para desactivarlo, entra en tu configuración:"
              )
            val disableLink =
              routeUrl(routes.Pref.form("notification")).map(_ + "#correspondence-email-notif")
            def gameUrl(op: CorrespondenceOpponent) = routeUrl(routes.Round.watcher(op.gameId, chess.White))
            mailer.sendOrSkip:
              Mailer.Message(
                to = email,
                subject = tresEm(lang)(
                  "Aviso diário de partidas por correspondência",
                  "Daily correspondence notice",
                  "Aviso diario de partidas por correspondencia"
                ),
                text = Mailer.txt.addServiceNote {
                  s"""$hello

${opponents.map(opponent => s"${showGame(opponent)} ${gameUrl(opponent)}").mkString("\n\n")}

$disableSettingNotice $disableLink"""
                },
                htmlBody = emailMessage(
                  p(hello),
                  opponents.map: opponent =>
                    li(
                      showGame(opponent),
                      Mailer.html.url(gameUrl(opponent), clickOrPaste = false)
                    ),
                  disableSettingNotice,
                  Mailer.html.url(disableLink),
                  serviceNote
                ).some
              )
    }

  private def showGame(opponent: CorrespondenceOpponent)(using lang: Lang) =
    val opponentName = opponent.opponentId.fold(tresEm(lang)("Anônimo", "Anonymous", "Anónimo"))(
      lightUser.syncFallback(_).name
    )
    opponent.remainingTime.fold(
      tresEm(lang)(
        s"É a sua vez na partida com $opponentName:",
        s"It's your turn in your game with $opponentName:",
        s"Es tu turno en la partida con $opponentName:"
      )
    ): remainingTime =>
      tresEm(lang)(
        s"Você tem ${translator.duration(remainingTime)} na partida com $opponentName:",
        s"You have ${translator.duration(remainingTime)} remaining in your game with $opponentName:",
        s"Tienes ${translator.duration(remainingTime)} en la partida con $opponentName:"
      )

  private def alsoSendAsPrivateMessage(user: User)(body: Lang => String): String =
    body(userLang(user)).tap: txt =>
      lila.common.Bus.pub(SystemMsg.standard(user.id, txt))

  private def sendAsPrivateMessageAndEmail(user: User)(subject: Lang => String, body: Lang => String): Funit =
    alsoSendAsPrivateMessage(user)(body).pipe: body =>
      userApi
        .email(user.id)
        .flatMapz: email =>
          given lang: Lang = userLang(user)
          mailer.sendOrSkip:
            Mailer.Message(
              to = email,
              subject = subject(lang),
              text = Mailer.txt.addServiceNote(body),
              htmlBody = standardEmail(body).some
            )

  private def sendAsPrivateMessageAndEmail[U: UserIdOf](
      to: U
  )(subject: Lang => String, body: Lang => String): Funit =
    userApi
      .byId(to)
      .flatMapz: user =>
        sendAsPrivateMessageAndEmail(user)(subject, body)

  private def userLang(user: User): Lang = user.realLang | lila.core.i18n.ptBrLang
