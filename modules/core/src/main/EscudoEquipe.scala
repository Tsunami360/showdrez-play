package lila.core

import java.time.YearMonth

import lila.core.userId.UserId

/* showdrez-play: quem carrega agora o escudo de campeão do mês da equipe (módulo equipeRanking).
 * Fica em memória porque aparece ao lado do nome no site inteiro; quem escreve é só o EquipeRankingApi. */
object EscudoEquipe:

  case class Escudo(mes: YearMonth, equipe: String)

  @volatile private var atuais: Map[UserId, Escudo] = Map.empty

  def de(user: UserId): Option[Escudo] = atuais.get(user)
  def todos: Map[UserId, Escudo] = atuais
  def troca(novos: Map[UserId, Escudo]): Unit = atuais = novos
