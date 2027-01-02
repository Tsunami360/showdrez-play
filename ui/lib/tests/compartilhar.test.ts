// As mesmas frases são conferidas no servidor em modules/game/src/test/CartaoPartidaTest.scala
import assert from 'node:assert/strict';
import { test } from 'node:test';

import type { GameData } from '../src/game/interfaces';
import type { StatusName } from '../src/game/status';

document.documentElement.lang = 'pt-BR';
globalThis.location = { origin: 'https://showdrez.com' } as Location;
const { compartilhavel, textoDaPartida } = await import('../src/game/compartilhar');
const { statusOf } = await import('../src/game/status');

const partida = (status: StatusName, game: Partial<GameData['game']> = {}, spectator = false): GameData =>
  ({
    game: {
      id: 'abcd1234',
      status: statusOf(status),
      turns: 30,
      fen: 'r1bqkbnr/pppp1ppp/2n5/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R b KQkq - 3 3',
      source: 'lobby',
      variant: { key: 'standard' },
      ...game,
    },
    player: { color: 'black', spectator, user: { id: 'ciclano', username: 'ciclano', title: 'NM' } },
    opponent: { color: 'white', user: { id: 'fulano', username: 'fulano' } },
  }) as unknown as GameData;

const link = 'https://showdrez.com/abcd1234';

test('quem jogou: "minha partida"', () =>
  assert.equal(
    textoDaPartida(partida('mate', { winner: 'black' })),
    `Veja minha partida no Showdrez Play: fulano × MN ciclano — ciclano venceu por xeque-mate em 15 lances. ${link}`,
  ));

test('quem não jogou: "esta partida"', () =>
  assert.equal(
    textoDaPartida(partida('outoftime', { winner: 'white' }, true)),
    `Veja esta partida no Showdrez Play: fulano × MN ciclano — fulano venceu por tempo em 15 lances. ${link}`,
  ));

test('quem jogou e volta depois, como espectador', () => {
  document.body.dataset.user = 'fulano';
  assert.match(textoDaPartida(partida('mate', { winner: 'black' }, true)), /^Veja minha partida/);
  delete document.body.dataset.user;
});

test('empates e em andamento', () => {
  const fim = (d: GameData) => textoDaPartida(d).split(' — ')[1];
  assert.equal(fim(partida('stalemate')), `empate por afogamento em 15 lances. ${link}`);
  assert.equal(fim(partida('draw', { threefold: true })), `empate por repetição em 15 lances. ${link}`);
  assert.equal(fim(partida('draw', { drawOffers: [30] })), `empate por acordo em 15 lances. ${link}`);
  assert.equal(fim(partida('draw')), `empate em 15 lances. ${link}`);
  assert.equal(fim(partida('started')), `ao vivo. ${link}`);
  assert.equal(fim(partida('cheat', { winner: 'white' })), `fulano venceu em 15 lances. ${link}`);
});

test('o link leva o tema de quem compartilha', () => {
  Object.assign(document.body.dataset, { board: 'blue-marble', pieceSet: 'merida' });
  assert.ok(textoDaPartida(partida('mate')).endsWith(` ${link}?b=blue-marble&p=merida`));
  delete document.body.dataset.board;
  delete document.body.dataset.pieceSet;
});

test('partida só do aparelho não tem link', () => {
  assert.equal(compartilhavel(partida('mate')), true);
  assert.equal(compartilhavel(partida('mate', { source: 'local' })), false);
  assert.equal(compartilhavel(partida('mate', { id: 'synthetic' })), false);
});
