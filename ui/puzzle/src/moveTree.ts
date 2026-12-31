import { Result } from '@badrap/result';
import { Chess, normalizeMove, Position } from 'chessops/chess';
import { INITIAL_FEN, makeFen, parseFen } from 'chessops/fen';
import { makeSanAndPlay, parseSan } from 'chessops/san';
import { isNormal, type Move, type NormalMove } from 'chessops/types';
import { makeUci, parseUci } from 'chessops/util';

import { plyOpponentColor } from 'lib/game';
import { completeNode } from 'lib/tree/node';
import { type TreeWrapper, path as pathOps } from 'lib/tree/tree';
import type { TreeNode, TreePath } from 'lib/tree/types';

import type PuzzleCtrl from './ctrl';

// showdrez-play: com `fen`, a árvore começa na posição do problema (problemas importados sem a
// partida de origem); sem `fen`, começa na posição inicial, como no lila original
export function pgnToTree(pgn: San[], fen?: string): TreeNode {
  const setup = fen ? parseFen(fen).unwrap() : undefined;
  const pos = setup ? Chess.fromSetup(setup).unwrap() : Chess.default();
  const startPly = setup ? (setup.fullmoves - 1) * 2 + (setup.turn === 'white' ? 0 : 1) : 0;
  const root: TreeNode = completeNode('standard')({
    ply: startPly,
    fen: fen ?? INITIAL_FEN,
  });
  let current = root;
  pgn.forEach((san, i) => {
    const move = parseSan(pos, san)!;
    pos.play(move);
    const nextNode = makeNode(pos.clone(), move, startPly + i + 1, san);
    current.children.push(nextNode);
    current = nextNode;
  });
  return root;
}

export function mergeSolution(root: TreeWrapper, initialPath: TreePath, solution: Uci[], pov: Color): void {
  const initialNode = root.nodeAtPath(initialPath);
  const pos = Chess.fromSetup(parseFen(initialNode.fen).unwrap()).unwrap();
  const fromPly = initialNode.ply;
  const nodes = solution.map((uci, i) => {
    const move = normalizeMove(pos, parseUci(uci)!);
    const san = makeSanAndPlay(pos, move);
    const node = makeNode(pos.clone(), move, fromPly + i + 1, san);
    if ((pov === 'white') === (node.ply % 2 === 1)) node.puzzle = 'good';
    return node;
  });
  root.addNodes(nodes, initialPath);
}

const makeNode = (pos: Position, move: Move, ply: number, san: San): TreeNode =>
  completeNode('standard')({
    ply,
    san,
    fen: makeFen(pos.toSetup()),
    uci: makeUci(move),
    pos: () => Result.ok(pos),
    children: [],
  });

export function nextCorrectMove(ctrl: PuzzleCtrl): NormalMove | undefined {
  if (ctrl.mode === 'view') return undefined;
  if (!pathOps.contains(ctrl.path, ctrl.initialPath)) return undefined;

  const playedByColor = plyOpponentColor(ctrl.node.ply);
  if (playedByColor === ctrl.pov) return undefined;

  const nodes = ctrl.nodeList.slice(pathOps.size(ctrl.initialPath) + 1);
  const nextUci = ctrl.data.puzzle.solution[nodes.length];
  const move = nextUci && parseUci(nextUci);

  return move && isNormal(move) ? move : undefined;
}
