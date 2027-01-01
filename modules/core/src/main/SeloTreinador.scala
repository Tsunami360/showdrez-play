package lila.core

/* showdrez-play: selo de treinador verificado. Só exibição, separado do título de jogador.
 * Banco (user4.selo), JSON e tela usam a mesma sigla.
 * A mesma tabela existe no navegador em ui/lib/src/view/userLink.ts. */
enum SeloTreinador(val sigla: String, val nome: String):
  case FST extends SeloTreinador("FST", "Treinador Sênior FIDE")
  case FT extends SeloTreinador("FT", "Treinador FIDE")
  case FI extends SeloTreinador("FI", "Instrutor FIDE")
  case NI extends SeloTreinador("NI", "Instrutor Nacional")
  case DI extends SeloTreinador("DI", "Instrutor de Desenvolvimento")
  case PROF extends SeloTreinador("PROF", "Professor de xadrez")

  /* dica ao passar o mouse */
  def dica: String =
    if this == PROF then s"$nome — verificado pelo Showdrez" else s"$nome — verificado"

object SeloTreinador:
  val porSigla: Map[String, SeloTreinador] = values.map(s => s.sigla -> s).toMap
