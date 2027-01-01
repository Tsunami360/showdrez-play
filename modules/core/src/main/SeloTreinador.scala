package lila.core

/* showdrez-play: selo de treinador verificado. Só exibição, separado do título de jogador.
 * Banco (user4.selo), JSON e tela usam a mesma sigla.
 * A mesma tabela existe no navegador em ui/lib/src/view/userLink.ts. */
enum SeloTreinador(val sigla: String, val nome: String, val en: String, val es: String):
  case FST
      extends SeloTreinador("FST", "Treinador Sênior FIDE", "FIDE Senior Trainer", "Entrenador Sénior FIDE")
  case FT extends SeloTreinador("FT", "Treinador FIDE", "FIDE Trainer", "Entrenador FIDE")
  case FI extends SeloTreinador("FI", "Instrutor FIDE", "FIDE Instructor", "Instructor FIDE")
  case NI extends SeloTreinador("NI", "Instrutor Nacional", "National Instructor", "Instructor Nacional")
  case DI
      extends SeloTreinador(
        "DI",
        "Instrutor de Desenvolvimento",
        "Developmental Instructor",
        "Instructor de Desarrollo"
      )
  case PROF extends SeloTreinador("PROF", "Professor de xadrez", "Chess teacher", "Profesor de ajedrez")

object SeloTreinador:
  val porSigla: Map[String, SeloTreinador] = values.map(s => s.sigla -> s).toMap
