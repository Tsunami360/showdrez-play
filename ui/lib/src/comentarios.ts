// showdrez-play: o servidor escreve os comentários do computador em português (modules/tree/Advice.scala).
// Para quem usa o site em outro idioma, eles são trocados só na tela.
import { tres } from './tres';

const trocas: [RegExp, string, string][] = [
  [/(^|\) )Imprecisão\./, '$1Inaccuracy.', '$1Imprecisión.'],
  [/(^|\) )Erro\./, '$1Mistake.', '$1Error.'],
  [/(^|\) )Capivarada\./, '$1Blunder.', '$1Error grave.'],
  [
    /O xeque-mate agora é inevitável\./,
    'Checkmate is now unavoidable.',
    'El jaque mate ahora es inevitable.',
  ],
  [
    /Não é a melhor sequência de mate\./,
    'Not the best checkmate sequence.',
    'No es la mejor secuencia de mate.',
  ],
  [
    /Perdeu a sequência de mate forçado\./,
    'Lost forced checkmate sequence.',
    'Perdió la secuencia de mate forzado.',
  ],
  [/(\S+) era melhor\./, '$1 was best.', '$1 era mejor.'],
  [/Brancas propõem empate/, 'White offers draw', 'Las blancas ofrecen tablas'],
  [/Pretas propõem empate/, 'Black offers draw', 'Las negras ofrecen tablas'],
];

export const comentarioNaTela = (texto: string): string =>
  trocas.reduce(
    (t, [re, en, es]) => t.replace(re, m => tres(m, m.replace(re, en), m.replace(re, es))),
    texto,
  );
