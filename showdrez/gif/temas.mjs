// showdrez-play: prepara os tabuleiros e as peças do cartão da partida (cartao.rs) a partir dos arquivos do site,
// desenhados pelo Chromium, para saírem iguais aos da tela. Rode de novo quando mudar Theme.scala ou PieceSet.scala:
//   PUPPETEER=<caminho do puppeteer> node showdrez/gif/temas.mjs
// Gera temas/*.jpg (tabuleiro 544×544), temas/*.png (12 peças de 68×68: brancas PNBRQK, pretas PNBRQK) e temas.rs.
import { createRequire } from 'node:module';
import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const aqui = path.dirname(fileURLToPath(import.meta.url));
const raiz = path.join(aqui, '../..');
const le = f => fs.readFileSync(path.join(raiz, f), 'utf8');
const puppeteer = createRequire(process.env.PUPPETEER ?? import.meta.url)('puppeteer');
const CASA = 68;

// só os 2D: a lista 3D vem depois, no mesmo arquivo
const tabuleiros = [...le('modules/pref/src/main/Theme.scala').split('object Theme3d')[0].matchAll(/Theme\("([^"]+)", "([^"]+)"/g)].map(m => [m[1], m[2]]);
const pecas = [...le('modules/pref/src/main/PieceSet.scala').split('object PieceSet3d')[0].matchAll(/PieceSet\("([^"]+)"/g)].map(m => m[1]);
const scss = le('ui/lib/css/theme/board/_boards.scss').split('$board-themes-3d')[0];
const azul = [...le('ui/lib/css/theme/board/_chessground.scss').matchAll(/data-board='([^']+)'\] \.is2d &\.last-move/g)].map(m => m[1]);
const cor = (nome, qual) => {
  const hex = scss.split(`'${nome}': (`)[1]?.split('\n  )')[0].match(new RegExp(`coord-color-${qual}: #([0-9a-f]+)`))[1];
  if (!hex) throw new Error(`sem cor de coordenada: ${nome}`);
  const h = hex.length === 3 ? [...hex].map(c => c + c).join('') : hex;
  return `[${[0, 2, 4].map(i => `${parseInt(h.slice(i, i + 2), 16)}.0`).join(', ')}]`;
};

const saida = path.join(aqui, 'temas');
fs.rmSync(saida, { recursive: true, force: true });
fs.mkdirSync(saida);
const b = await puppeteer.launch({ headless: true, args: ['--no-sandbox', '--allow-file-access-from-files'] });
const p = await b.newPage();
const pagina = path.join(saida, '_.html');
async function desenha(urls, larg, arquivo, fundo) {
  const alt = urls.length > 1 ? CASA : larg;
  await p.setViewport({ width: urls.length * larg, height: alt });
  fs.writeFileSync(pagina, `<body style="margin:0;display:flex">${urls.map(u => `<div style="width:${larg}px;height:${alt}px;background:url('file://${path.join(raiz, u)}') center/cover"></div>`).join('')}`);
  for (const u of urls) if (!fs.existsSync(path.join(raiz, u))) throw new Error(`falta ${u}`);
  await p.goto(`file://${pagina}`, { waitUntil: 'networkidle0' });
  await p.screenshot({ path: path.join(saida, arquivo), omitBackground: !fundo });
}
for (const [nome, arq] of tabuleiros) {
  await desenha([`public/images/board/${arq}`], CASA * 8, `${nome}.tmp.png`, true);
  // 4:4:4 para as bordas das casas não mancharem
  execFileSync('convert', [`${saida}/${nome}.tmp.png`, '-strip', '-sampling-factor', '4:4:4', '-quality', '92', `${saida}/${nome}.jpg`]);
  fs.rmSync(`${saida}/${nome}.tmp.png`);
}
for (const nome of pecas) {
  const ext = fs.existsSync(path.join(raiz, `public/piece/${nome}/wP.svg`)) ? 'svg' : 'webp';
  await desenha([...'wb'].flatMap(c => [...'PNBRQK'].map(t => `public/piece/${nome}/${c}${t}.${ext}`)), CASA, `${nome}.png`);
}
await desenha(['public/images/board/horsey.last-move.png'], CASA, 'horsey-lance.png');
await b.close();
fs.rmSync(pagina);

fs.writeFileSync(
  path.join(aqui, 'temas.rs'),
  `//! Gerado por showdrez/gif/temas.mjs: não edite à mão.

pub struct Tabuleiro {
    pub nome: &'static str,
    pub jpeg: &'static [u8],
    /// cores das coordenadas na tela: casas claras e escuras
    pub claro: [f32; 3],
    pub escuro: [f32; 3],
    /// o site destaca o último lance em azul, e não em verde
    pub lance_azul: bool,
}

pub const TABULEIROS: [Tabuleiro; ${tabuleiros.length}] = [
${tabuleiros.map(([n]) => `    Tabuleiro {
        nome: "${n}",
        jpeg: include_bytes!("../temas/${n}.jpg"),
        claro: ${cor(n, 'white')},
        escuro: ${cor(n, 'black')},
        lance_azul: ${azul.includes(n)},
    },`).join('\n')}
];

pub const PECAS: [(&str, &[u8]); ${pecas.length}] = [
${pecas.map(n => `    ("${n}", include_bytes!("../temas/${n}.png")),`).join('\n')}
];

pub const LANCE_HORSEY: &[u8] = include_bytes!("../temas/horsey-lance.png");
`,
);
console.log(`${tabuleiros.length} tabuleiros, ${pecas.length} conjuntos de peças`);
