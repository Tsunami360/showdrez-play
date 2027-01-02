import { isTouchDevice } from '@/device';
// showdrez-play: botão "Compartilhar" da partida. No celular abre o compartilhamento do aparelho;
// no computador, uma janela com WhatsApp e "Copiar link".
// As frases são as mesmas do cartão do link: modules/game/src/main/CartaoPartida.scala.
import { escapeHtml, myUserId } from '@/index';
import { tres } from '@/tres';
import { domDialog } from '@/view/dialog';
import { displayTitle } from '@/view/userLink';

import type { GameData, Player } from './interfaces';
import { finished, aborted } from './status';
import { insufficientMaterial } from './view/status';

// fora: partida contra o robô que roda só no aparelho, análise avulsa e estudo (o link deles não é de partida)
export const compartilhavel = (d: GameData): boolean =>
  d.game.source !== 'local' && /^\w{8}$/.test(d.game.id) && d.game.id !== 'synthetic';

// sempre o endereço público: o da barra pode ter o código secreto de quem joga.
// Leva o tabuleiro e as peças de quem compartilha, para o cartão sair igual à tela (app/mashup/TemaDoCartao.scala)
export const linkDaPartida = (d: GameData): string => {
  const { board, pieceSet } = document.body.dataset;
  const tema = board && pieceSet ? `?b=${board}&p=${pieceSet}` : '';
  return `${location.origin}/${d.game.id}${tema}`;
};

const nome = (p: Player): string =>
  p.ai
    ? tres(`Stockfish nível ${p.ai}`, `Stockfish level ${p.ai}`, `Stockfish nivel ${p.ai}`)
    : p.user?.username || p.name || tres('Anônimo', 'Anonymous', 'Anónimo');

const comTitulo = (p: Player): string => (p.user?.title ? `${displayTitle(p.user.title)} ` : '') + nome(p);

const quantosLances = (d: GameData): number =>
  Math.floor((d.game.turns - (d.game.startedAtTurn || 0) + 1) / 2);

const lances = (n: number): string =>
  `${n} ` + (n === 1 ? tres('lance', 'move', 'jugada') : tres('lances', 'moves', 'jugadas'));

function como(d: GameData): string {
  const g = d.game;
  const semMaterial = tres(
    'por material insuficiente',
    'by insufficient material',
    'por material insuficiente',
  );
  switch (g.status.name) {
    case 'mate':
      return tres('por xeque-mate', 'by checkmate', 'por jaque mate');
    case 'resign':
    case 'timeout':
      return g.winner ? tres('por abandono', 'by resignation', 'por abandono') : '';
    case 'outoftime':
      return g.winner ? tres('por tempo', 'on time', 'por tiempo') : semMaterial;
    case 'noStart':
      return g.winner ? tres('por ausência', 'by forfeit', 'por incomparecencia') : '';
    case 'variantEnd':
      return tres('pela regra da variante', 'by variant rules', 'por la regla de la variante');
    case 'stalemate':
      return tres('por afogamento', 'by stalemate', 'por ahogado');
    case 'insufficientMaterialClaim':
      return semMaterial;
    case 'draw':
      if (insufficientMaterial(g.variant.key, g.fen)) return semMaterial;
      if (g.fiftyMoves || g.fen.split(' ')[4] === '100')
        return tres('pela regra dos 50 lances', 'by the 50-move rule', 'por la regla de los 50 movimientos');
      if (g.threefold) return tres('por repetição', 'by repetition', 'por repetición');
      if (g.drawOffers?.some(turn => turn >= g.turns))
        return tres('por acordo', 'by agreement', 'por acuerdo');
      return '';
    default:
      return '';
  }
}

function resultado(d: GameData): string {
  const g = d.game;
  if (aborted(d)) return tres('partida cancelada', 'game aborted', 'partida cancelada');
  if (!finished(d))
    return g.source === 'import'
      ? tres('partida importada', 'imported game', 'partida importada')
      : tres('ao vivo', 'live now', 'en vivo');
  const quem = g.winner && nome(d.player.color === g.winner ? d.player : d.opponent);
  const quemVenceu = !quem
    ? g.status.name === 'unknownFinish'
      ? tres('partida encerrada', 'game over', 'partida finalizada')
      : tres('empate', 'draw', 'tablas')
    : nome(d.player) === nome(d.opponent)
      ? g.winner === 'white'
        ? tres('as brancas venceram', 'White won', 'las blancas ganaron')
        : tres('as pretas venceram', 'Black won', 'las negras ganaron')
      : tres(`${quem} venceu`, `${quem} won`, `${quem} ganó`);
  const n = quantosLances(d);
  return [quemVenceu, como(d), n > 0 && `${tres('em', 'in', 'en')} ${lances(n)}`].filter(Boolean).join(' ');
}

// quem vê a própria partida depois do fim recebe os dados de espectador: aí vale a conta
const jogou = (d: GameData): boolean => {
  const eu = myUserId();
  return !d.player.spectator || (!!eu && [d.player, d.opponent].some(p => p.user?.id === eu));
};

export function textoDaPartida(d: GameData): string {
  const [brancas, pretas] = d.player.color === 'white' ? [d.player, d.opponent] : [d.opponent, d.player];
  const abertura = jogou(d)
    ? tres('Veja minha partida', 'Check out my game', 'Mira mi partida')
    : tres('Veja esta partida', 'Check out this game', 'Mira esta partida');
  const onde = tres('no Showdrez Play', 'on Showdrez Play', 'en Showdrez Play');
  return `${abertura} ${onde}: ${comTitulo(brancas)} × ${comTitulo(pretas)} — ${resultado(d)}. ${linkDaPartida(d)}`;
}

export const rotuloCompartilhar = (): string => tres('Compartilhar', 'Share', 'Compartir');

export function compartilharPartida(d: GameData): void {
  const texto = textoDaPartida(d);
  if (isTouchDevice() && typeof navigator.share === 'function')
    // o link vai só no texto: com "url" à parte, o WhatsApp repete ou perde um dos dois
    navigator.share({ text: texto }).catch((e: Error) => {
      if (e.name !== 'AbortError') janela(texto, linkDaPartida(d)); // AbortError: a pessoa desistiu
    });
  else janela(texto, linkDaPartida(d));
}

function janela(texto: string, link: string): void {
  void domDialog({
    class: 'compartilhar',
    css: [{ key: 'bits.compartilhar' }],
    htmlText: `
      <h2>${tres('Compartilhar partida', 'Share game', 'Compartir partida')}</h2>
      <p class="compartilhar__texto">${escapeHtml(texto)}</p>
      <div class="compartilhar__botoes">
        <a class="button compartilhar__whatsapp" href="https://wa.me/?text=${encodeURIComponent(texto)}" target="_blank" rel="noopener noreferrer">WhatsApp</a>
        <button type="button" class="button button-metal compartilhar__copiar">${tres('Copiar link', 'Copy link', 'Copiar enlace')}</button>
      </div>`,
    closeButton: true,
    modal: true,
    show: true,
    easyClose: 'clickOutside',
    focus: '.compartilhar__whatsapp',
    actions: {
      selector: '.compartilhar__copiar',
      listener: async (_, dlg) => {
        const botao = dlg.view.querySelector<HTMLElement>('.compartilhar__copiar')!;
        try {
          await navigator.clipboard.writeText(link);
          botao.textContent = tres('Link copiado', 'Link copied', 'Enlace copiado');
        } catch {
          // telas internas de outros apps podem negar a área de transferência
          botao.textContent = link;
          botao.classList.add('compartilhar__copiar--manual');
        }
      },
    },
  });
}
