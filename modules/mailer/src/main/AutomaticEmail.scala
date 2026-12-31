package lila.mailer

import play.api.i18n.Lang
import scalatags.Text.all.*

import lila.core.config.RouteUrl
import lila.core.i18n.I18nKey.emails as trans
import lila.core.i18n.Translator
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

  val regards = """Um abraço,

Equipe Showdrez"""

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
      body = alsoSendAsPrivateMessage(user): _ =>
        s"""Olá,

O seu título de ${lila.core.TituloBr.nome(title)} (${lila.core.TituloBr.sigla(title)}) foi confirmado no Showdrez.
Ele já aparece no seu perfil: ${routeUrl(routes.User.show(user.username))}.

$regards
"""
      _ <- emailOption.so { email =>
        given Lang = userLang(user)
        mailer.sendOrSkip:
          Mailer.Message(
            to = email,
            subject = s"Título de ${lila.core.TituloBr.nome(title)} confirmado no Showdrez",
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
      subject = _ => "Perfil de treinador liberado no Showdrez",
      body = _ => s"""Olá,

É um prazer receber você como treinador(a) no Showdrez.
O seu perfil de treinador(a) está em ${routeUrl(routes.Coach.edit)}.

$regards
"""
    )

  def onFishnetKey(userId: UserId, key: String): Funit =
    sendAsPrivateMessageAndEmail(userId)(
      subject = _ => "A sua chave particular do fishnet",
      body = _ =>
        s"""Olá,

Esta mensagem traz a sua chave particular do fishnet. Trate-a como uma senha. Você pode usar a mesma chave em várias máquinas, até ao mesmo tempo, mas não a compartilhe com ninguém.

Muito obrigado pela ajuda! Com ela, mais jogadores terão análises rápidas das suas partidas.

A sua chave é:

$key

$regards
"""
    )

  def onAppealReply(user: User): Funit =
    val url = routeUrl(routes.Appeal.home)
    sendAsPrivateMessageAndEmail(user)(
      subject = _ => "Resposta ao seu recurso no Showdrez",
      body = _ => s"""Olá,

A moderação respondeu ao seu recurso. Para ver a resposta, acesse: $url

$regards
"""
    )

  def delete(user: User): Funit =
    val body =
      s"""Olá,

Conforme o seu pedido, a conta "${user.username}" do Showdrez será excluída em 7 dias.

$regards
"""
    userApi.emailOrPrevious(user.id).flatMapz { email =>
      given Lang = userLang(user)
      mailer.sendOrSkip:
        Mailer.Message(
          to = email,
          subject = "Exclusão da sua conta no Showdrez",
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
            body = _ =>
              s"""Obrigado por apoiar o Showdrez!

O seu apoio ajuda a manter o site no ar. Como agradecimento, a sua conta agora tem as asas de apoiador."""
          )

  def onPatronStop(userId: UserId): Funit =
    userApi
      .byId(userId)
      .map:
        _.foreach: user =>
          alsoSendAsPrivateMessage(user)(
            body = _ =>
              s"""Fim do apoio ao Showdrez

Obrigado pelo seu apoio no último mês."""
          )

  def onPatronGift(from: UserId, to: UserId, lifetime: Boolean): Funit =
    userApi
      .pair(from, to)
      .map:
        _.foreach: (from, to) =>
          val wings =
            if lifetime then "asas de apoiador vitalício"
            else "asas de apoiador por um mês"
          alsoSendAsPrivateMessage(from): _ =>
            s"""Você deu a @${to.username} $wings. Muito obrigado!"""
          alsoSendAsPrivateMessage(to): _ =>
            s"""@${from.username} deu a você $wings!"""

  def onPatronFree(dest: User): Unit =
    alsoSendAsPrivateMessage(dest)(
      body = _ => s"""Obrigado por participar da nossa comunidade!
Como agradecimento, você ganhou asas de apoiador por um mês."""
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
            given Lang = userLang(userWithEmail.user)
            val hello =
              "Olá! Obrigado por jogar xadrez por correspondência no Showdrez."
            val disableSettingNotice =
              "Você recebe este e-mail porque ativou o aviso de partidas por correspondência. Para desativar, acesse as suas configurações:"
            val disableLink =
              routeUrl(routes.Pref.form("notification")).map(_ + "#correspondence-email-notif")
            def gameUrl(op: CorrespondenceOpponent) = routeUrl(routes.Round.watcher(op.gameId, chess.White))
            mailer.sendOrSkip:
              Mailer.Message(
                to = email,
                subject = "Aviso diário de partidas por correspondência",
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

  private def showGame(opponent: CorrespondenceOpponent)(using Lang) =
    val opponentName = opponent.opponentId.fold("Anônimo")(lightUser.syncFallback(_).name)
    opponent.remainingTime.fold(s"É a sua vez na partida com $opponentName:"): remainingTime =>
      s"Você tem ${translator.duration(remainingTime)} na partida com $opponentName:"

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
