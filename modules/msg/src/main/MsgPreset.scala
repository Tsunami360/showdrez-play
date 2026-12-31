package lila.msg

import lila.core.LightUser
import lila.core.id.ForumCategId
import lila.core.team.LightTeam

object MsgPreset:

  import lila.core.msg.MsgPreset as Msg

  private val baseUrl = "https://showdrez.com"

  def maxFollow(username: UserName, max: Max) =
    Msg(
      name = "Limite de pessoas seguidas atingido!",
      text = s"""Não é possível seguir mais de $max jogadores no Showdrez.
Para seguir novos jogadores, deixe de seguir alguns em $baseUrl/@/$username/following.

Obrigado pela compreensão.""",
      mustRead = false
    )

  def forumRelocation(title: String, newUrl: String) =
    s"""A moderação moveu a sua mensagem "$title" para outro fórum. Ela está aqui: $baseUrl$newUrl."""

  object forumDeletion:

    val presets = List(
      "acusação em público",
      "desrespeito a outros jogadores",
      "spam",
      "comportamento inadequado",
      "fórum errado",
      "conteúdo gerado por IA"
    )

    def byModerator = compose("A moderação")

    def byTeamLeader(forumId: ForumCategId) = compose(s"A liderança da equipe de $baseUrl/forum/$forumId")

    def byBlogAuthor(user: UserName) = compose(by = s"A autoria do blog ($user)")

    private def compose(by: String)(reason: String, forumPost: String) =
      s"""$by apagou a sua mensagem abaixo por este motivo: $reason. Leia as regras do Showdrez: $baseUrl/terms-of-service
----
$forumPost
    """

  def newPermissions(by: LightUser, team: LightTeam, perms: Iterable[String], teamUrl: Url) =
    s"""@${by.name} mudou as suas permissões de liderança na equipe "${team.name}".
Suas novas permissões são: ${perms.mkString(", ")}.
${teamUrl}"""

  def payoutEligible(payoutsUrl: Url, msg: lila.core.msg.PayoutMessages) =
    import msg.*
    val deadline = finishedAt.atZone(java.time.ZoneOffset.UTC).toLocalDate.plusMonths(6)
    Msg(
      name = "Pagamento de prêmio",
      text = s"""Parabéns pela sua colocação em $tourName! $tourUrl

O Showdrez oferece prêmios aos primeiros colocados deste torneio, e você pode ter direito a um.

Acesse $payoutsUrl para informar os dados do pagamento. O prazo para pedir o prêmio é $deadline.""",
      mustRead = true
    )

  def apiTokenRevoked(url: String) =
    s"""O seu token de API do Showdrez foi encontrado no GitHub

Encontramos um dos seus tokens de API em um repositório público do GitHub, neste endereço:

$url

O token foi revogado automaticamente para proteger a sua conta.
    """
