package lila.playban

final private class PlaybanFeedback(
    chatApi: lila.core.chat.ChatApi,
    lightUser: lila.core.LightUser.Getter
)(using Executor):

  private val tempBan = "pode levar a restrições temporárias para jogar."

  def abort(pov: Pov): Unit = tell(pov, s"Atenção, {user}. Cancelar partidas demais $tempBan")

  def noStart(pov: Pov): Unit = tell(pov, s"Atenção, {user}. Não começar as partidas $tempBan")

  def rageQuit(pov: Pov): Unit = tell(pov, s"Atenção, {user}. Sair das partidas sem abandonar $tempBan")

  def sitting(pov: Pov): Unit =
    tell(
      pov,
      s"Lembrete, {user}. Deixar o tempo acabar várias vezes ou demorar para abandonar em posição perdida $tempBan"
    )

  def quickResign(pov: Pov): Unit = tell(pov, s"Atenção, {user}. Abandonar partidas rápido demais $tempBan")

  private def tell(pov: Pov, template: String): Unit =
    pov.player.userId.foreach { userId =>
      lightUser(userId).foreach { light =>
        val message = template.replace("{user}", light.fold(userId.value)(_.name.value))
        chatApi.volatile(pov.gameId.into(ChatId), message, _.round)
      }
    }

object PlaybanFeedback:

  val sittingAutoPreset = lila.core.msg.MsgPreset(
    name = "Atenção: sair das partidas ou deixar o tempo correr",
    text =
      """No seu histórico há várias partidas em que você saiu ou deixou o tempo acabar em vez de jogar ou abandonar.
  Isso é muito desagradável para os adversários. Se continuar, podemos ter de encerrar a sua conta.""",
    mustRead = true
  )
