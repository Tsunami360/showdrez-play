// showdrez-play: gera as imagens da marca Showdrez (coroa) por cima dos arquivos de logo do lila
// em public/logo/, mantendo os nomes originais para não mexer nas referências do código.
// A coroa e o nome Showdrez são marca do Showdrez e NÃO estão sob a AGPL (ver showdrez/LEIA-ME.md).
// Uso: node showdrez/marca/gerar.mjs  (precisa do puppeteer; rodar na raiz do repositório)
import fs from 'node:fs'
import path from 'node:path'
import os from 'node:os'
import { createRequire } from 'node:module'
const require = createRequire(process.env.PUPPETEER_DE ?? import.meta.url)
const puppeteer = require('puppeteer')

const RAIZ = process.cwd(), LOGO = path.join(RAIZ, 'public/logo'), FONTE = path.join(RAIZ, 'public/font')
const ROXO = '#7c3aed', FUNDO = '#0f0e11'
const COROA = 'M3 8l3 9h12l3-9-4.5 3L12 5 7.5 11 3 8zM6 18h12v2H6z' // grade 24x24
const quadrado = (fundo, coroa) =>
  `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512"><rect width="512" height="512" rx="77" fill="${fundo}"/><path transform="translate(102.4 102.4) scale(12.8)" fill="${coroa}" d="${COROA}"/></svg>`
const mono = cor => `<svg xmlns="http://www.w3.org/2000/svg" viewBox="2 3 20 18"><path fill="${cor}" d="${COROA}"/></svg>`

const svgs = {
  'lichess-favicon.svg': quadrado(ROXO, '#fff'),
  'lichess-favicon-invert.svg': quadrado('#fff', ROXO), // o lila alterna os dois no título quando é a sua vez
  'lichess.svg': mono('#000'),
  'lichess-white.svg': mono('#fff'),
}
for (const [n, s] of Object.entries(svgs)) fs.writeFileSync(path.join(LOGO, n), s + '\n')

const b = await puppeteer.launch({ headless: true, args: ['--no-sandbox'] })
const p = await b.newPage()
async function png(nome, w, h, html) {
  await p.setViewport({ width: w, height: h, deviceScaleFactor: 1 })
  // como arquivo local (file://), para o Chrome aceitar as fontes do lila em public/font
  const tmp = path.join(os.tmpdir(), 'showdrez-marca.html')
  fs.writeFileSync(tmp, `<html><head><style>html,body{margin:0;width:${w}px;height:${h}px;overflow:hidden;background:transparent}svg{display:block;width:100%;height:100%}</style></head><body>${html}</body></html>`)
  await p.goto(`file://${tmp}`, { waitUntil: 'load' })
  await p.evaluate(() => document.fonts.ready)
  await p.screenshot({ path: path.join(LOGO, nome), omitBackground: true, clip: { x: 0, y: 0, width: w, height: h } })
}
for (const t of [32, 48, 64, 128, 192, 256, 512, 1024]) await png(`lichess-favicon-${t}.png`, t, t, svgs['lichess-favicon.svg'])
await png('lichess-favicon-32-invert.png', 32, 32, svgs['lichess-favicon-invert.svg'])
await png('lichess-mono-128.png', 128, 128, `<div style="padding:14px;box-sizing:border-box;width:128px;height:128px">${mono('#fff')}</div>`) // selo das notificações (Android): branco sem fundo

// imagem de compartilhamento (og:image), 1200x630
const f = n => `url(file://${FONTE}/${n})`
await png('lichess-tile-wide.png', 1200, 630, `
<style>@font-face{font-family:N;src:${f('noto-sans-latin.woff2')}}@font-face{font-family:R;src:${f('roboto-latin.woff2')}}</style>
<div style="width:1200px;height:630px;background:${FUNDO};display:flex;align-items:center;gap:72px;padding:0 110px;box-sizing:border-box;font-family:N,sans-serif">
  <div style="width:300px;height:300px;flex:none">${quadrado(ROXO, '#fff')}</div>
  <div>
    <div style="font-family:R,sans-serif;font-size:118px;font-weight:300;color:#fff;letter-spacing:-1px;line-height:1">showdrez</div>
    <div style="font-size:40px;color:#a78bfa;margin-top:26px">Partidas e torneios de xadrez</div>
    <div style="font-size:26px;color:#8b8994;margin-top:44px">showdrez.com</div>
  </div>
</div>`)
// na raiz de public/: ícone do iPhone (quadrado cheio, o iOS arredonda) e favicon.ico (PNGs dentro)
await png('../apple-touch-icon.png', 180, 180, quadrado(ROXO, '#fff').replace(' rx="77"', ''))
const lados = [16, 32, 48, 64, 128, 256], pngs = []
for (const t of lados) {
  await png('../ico.tmp.png', t, t, svgs['lichess-favicon.svg'])
  pngs.push(fs.readFileSync(path.join(RAIZ, 'public/ico.tmp.png')))
}
fs.unlinkSync(path.join(RAIZ, 'public/ico.tmp.png'))
const cab = Buffer.alloc(6 + 16 * lados.length)
cab.writeUInt16LE(1, 2); cab.writeUInt16LE(lados.length, 4)
let pos = cab.length
lados.forEach((t, i) => {
  const o = 6 + 16 * i
  cab[o] = cab[o + 1] = t % 256 // 256 é gravado como 0
  cab.writeUInt16LE(1, o + 4); cab.writeUInt16LE(32, o + 6)
  cab.writeUInt32LE(pngs[i].length, o + 8); cab.writeUInt32LE(pos, o + 12)
  pos += pngs[i].length
})
fs.writeFileSync(path.join(RAIZ, 'public/favicon.ico'), Buffer.concat([cab, ...pngs]))

await b.close()
console.log('marca gerada em public/logo/ e public/')
