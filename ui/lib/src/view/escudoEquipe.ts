import { h, type VNode } from 'snabbdom';

// showdrez-play: escudo do campeão do mês da equipe, ao lado do nome.
// A lista { id: dica } vem pronta do servidor em body[data-escudos], já no idioma da pessoa.
let escudos: Map<string, string> | undefined;

export const dicaEscudo = (nome: string): string | undefined => {
  escudos ??= new Map<string, string>(
    Object.entries(JSON.parse(globalThis.document?.body?.dataset.escudos ?? '{}')),
  );
  return escudos.get(nome.toLowerCase());
};

export const userEscudo = (nome: string): VNode | undefined => {
  const dica = dicaEscudo(nome);
  return dica ? h('span.uescudo', { attrs: { title: dica, role: 'img', 'aria-label': dica } }) : undefined;
};
