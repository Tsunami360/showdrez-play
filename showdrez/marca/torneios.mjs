// SEM USO desde 01/01/2027: as imagens de link agora são artes do Daniel (public/logo/og-*.jpg, ver LEIA-ME).
// showdrez-play: gera as imagens de link (og:image) dos torneios, uma por ritmo, em public/logo/torneio-*.png.
// Modelo aprovado em 31/12/2026. A coroa e o nome Showdrez são marca do Showdrez e NÃO estão sob a AGPL.
// Uso, na raiz do repositório: node showdrez/marca/torneios.mjs <pasta com Montserrat.ttf (variável) e NotoColorEmoji.ttf>
// Precisa do puppeteer e do sharp (PUPPETEER_DE e SHARP_DE: pasta/ de onde carregar cada um).
import fs from 'node:fs'
import path from 'node:path'
import os from 'node:os'
import { createRequire } from 'node:module'
const FONTES = path.resolve(process.argv[2] ?? '.'), REPO = process.cwd(), SAIDA = path.join(REPO, 'public/logo')
const puppeteer = createRequire(process.env.PUPPETEER_DE ?? import.meta.url)('puppeteer')
const sharp = createRequire(process.env.SHARP_DE ?? import.meta.url)('sharp')
const CSS = `*{margin:0;box-sizing:border-box}
body{width:1200px;height:630px;overflow:hidden;font-family:Montserrat,Inter,sans-serif;background:#0f0e14;color:#fff}
.wrap{position:relative;width:1200px;height:630px;background:radial-gradient(circle at 78% 50%,#3b1f78 0%,#16121f 45%,#0f0e14 75%)}
.left{position:absolute;left:64px;top:56px;width:600px;height:518px;display:flex;flex-direction:column}
.brand{display:flex;align-items:center;gap:14px;font-size:34px;font-weight:600;letter-spacing:.5px}
.brand b{color:#a78bfa;font-weight:800}
.badge{margin-top:40px;display:inline-flex;align-self:flex-start;align-items:center;gap:14px;background:rgba(124,58,237,.18);border:2px solid #7c3aed;border-radius:14px;padding:10px 20px 10px 14px}
.badge .lbl{font-size:30px;font-weight:800;letter-spacing:2px}
.badge .tc{font-size:30px;font-weight:800;color:#e8b23a;margin-left:6px}
.emo{font-family:"Noto Color Emoji";font-size:40px;line-height:1}
.name{margin-top:26px;font-size:58px;font-weight:900;line-height:1.05;letter-spacing:-.5px}
.fmt{margin-top:18px;font-size:26px;color:#cfc8e8;font-weight:500}
.foot{margin-top:auto;display:flex;align-items:center;gap:18px}
.when{font-size:30px;font-weight:800;color:#e8b23a}
.cta{background:#7c3aed;border-radius:12px;padding:14px 24px;font-size:24px;font-weight:800}
.board{position:absolute;right:56px;top:75px;width:480px;height:480px;display:grid;grid-template-columns:repeat(8,1fr);border-radius:14px;overflow:hidden;
 transform:perspective(1100px) rotateY(-14deg) rotateX(6deg);box-shadow:0 30px 70px rgba(0,0,0,.6),0 0 0 6px #241a3a,0 0 60px rgba(124,58,237,.45)}
.sq{display:flex;align-items:center;justify-content:center}
.l{background:#b49cf0}.d{background:#5b3fa8}
.pc{font-family:"DejaVu Sans";font-size:50px;line-height:1}
.pc.w{color:#fff;text-shadow:0 0 1px #000,0 2px 3px rgba(0,0,0,.6);-webkit-text-stroke:1.2px #2a1f45}
.pc.b{color:#16121f}
.ico{margin-top:46px;width:104px;height:104px;border-radius:24px;background:rgba(124,58,237,.2);border:2px solid #7c3aed;display:flex;align-items:center;justify-content:center}.ico svg{width:64px;height:64px}.ico .emo{font-size:62px}.kick{margin-top:90px;font-size:30px;font-weight:800;letter-spacing:6px;color:#e8b23a}.big{margin-top:4px!important;font-size:96px!important;letter-spacing:1px!important}.bigico{position:absolute;right:136px;top:155px;width:320px;height:320px;border-radius:50%;background:radial-gradient(circle,#2a1a4f 0%,#1a1130 70%);border:4px solid #e8b23a;box-shadow:0 0 70px rgba(232,178,58,.35),0 20px 50px rgba(0,0,0,.6);display:flex;align-items:center;justify-content:center}.bigico svg{width:300px!important;height:300px!important}.bigico .emo{font-size:190px}.url{position:absolute;right:64px;bottom:22px;font-size:20px;color:#8f86ad;font-weight:600}
`
const BALA = `<svg viewBox="0 0 240 240" width="200" height="200" xmlns="http://www.w3.org/2000/svg"> <defs>  <linearGradient id="tip" x1="0" y1="0" x2="0" y2="1">   <stop offset="0" stop-color="#ffd2a1"/><stop offset=".35" stop-color="#e88a45"/><stop offset=".75" stop-color="#b4521f"/><stop offset="1" stop-color="#7a3312"/>  </linearGradient>  <linearGradient id="case" x1="0" y1="0" x2="0" y2="1">   <stop offset="0" stop-color="#fff1b8"/><stop offset=".3" stop-color="#f2c447"/><stop offset=".7" stop-color="#c8901f"/><stop offset="1" stop-color="#8a5a10"/>  </linearGradient>  <linearGradient id="trail" x1="1" y1="0" x2="0" y2="0">   <stop offset="0" stop-color="#e8b23a" stop-opacity=".9"/><stop offset="1" stop-color="#e8b23a" stop-opacity="0"/>  </linearGradient>  <radialGradient id="flash" cx=".5" cy=".5" r=".5">   <stop offset="0" stop-color="#fff6d0" stop-opacity=".9"/><stop offset="1" stop-color="#e8b23a" stop-opacity="0"/>  </radialGradient> </defs> <g transform="rotate(-30 120 120) translate(-20 4)">  <!-- speed lines -->  <rect x="6" y="96" width="70" height="6" rx="3" fill="url(#trail)"/>  <rect x="18" y="116" width="58" height="8" rx="4" fill="url(#trail)"/>  <rect x="2" y="138" width="74" height="6" rx="3" fill="url(#trail)"/>  <rect x="28" y="84" width="40" height="3" rx="1.5" fill="url(#trail)" opacity=".7"/>  <rect x="30" y="153" width="40" height="3" rx="1.5" fill="url(#trail)" opacity=".7"/>  <g transform="translate(0 120) scale(1 1.6) translate(0 -120)"><!-- glow -->  <ellipse cx="150" cy="120" rx="80" ry="46" fill="url(#flash)" opacity=".35"/>  <!-- casing -->  <rect x="78" y="92" width="76" height="56" rx="5" fill="url(#case)"/>  <rect x="78" y="92" width="10" height="56" rx="3" fill="#9a6a14"/>  <rect x="92" y="92" width="4" height="56" fill="#fff3c4" opacity=".55"/>  <rect x="140" y="92" width="5" height="56" fill="#8a5a10" opacity=".55"/>  <!-- tip -->  <path d="M152 94 L176 94 C206 96 224 110 230 120 C224 130 206 144 176 146 L152 146 Z" fill="url(#tip)"/>  <path d="M160 100 C190 101 210 110 218 118" stroke="#fff2dc" stroke-width="4" fill="none" stroke-linecap="round" opacity=".75"/> </g></g></svg>`
const LOGO = fs.readFileSync(path.join(REPO, 'public/logo/lichess-favicon.svg'), 'utf8')
const emo = e => `<span class="emo">${e}</span>`
const V = [['bullet', 'BULLET', BALA], ['blitz', 'BLITZ', emo('🔥')], ['rapida', 'RÁPIDA', emo('🐇')], ['classico', 'CLÁSSICO', emo('🐢')]]
const casas = Array.from({ length: 64 }, (_, i) => `<div class="sq ${((i >> 3) + i) % 2 ? 'd' : 'l'}"></div>`).join('')
const face = (n, f, w) => `@font-face{font-family:"${n}";src:url(file://${f});font-weight:${w}}`
const b = await puppeteer.launch({ headless: true, args: ['--no-sandbox', '--allow-file-access-from-files'] })
for (const [id, rotulo, icone] of V) {
  const html = `<!DOCTYPE html><html><head><meta charset="utf-8"><style>
${face('Montserrat', FONTES + '/Montserrat.ttf', '100 900')}${face('Noto Color Emoji', FONTES + '/NotoColorEmoji.ttf', '400')}${face('RobotoLila', REPO + '/public/font/roboto-latin.woff2', '100 900')}
${CSS}
.brand svg{width:46px;height:46px;flex:none}.brand span{font-family:RobotoLila;font-weight:300;font-size:42px;line-height:41px;letter-spacing:-.35px}</style></head><body><div class="wrap">
<div class="left">
 <div class="brand" style="height:42px">${LOGO}<span>showdrez</span></div>
 
 <div class="kick">TORNEIO</div>
 <div class="name big">${rotulo}</div>
 <div class="fmt">Xadrez online grátis · em português</div>
 <div class="foot"><span class="cta">Entrar no torneio</span></div>
</div>
<div class="board">${casas}</div><div class="bigico">${icone}</div>
<div class="url">showdrez.com</div>
</div></body></html>`
  const arq = path.join(os.tmpdir(), `showdrez-torneio-${id}.html`); fs.writeFileSync(arq, html)
  const p = await b.newPage(); await p.setViewport({ width: 1200, height: 630 })
  await p.goto('file://' + arq, { waitUntil: 'load' }); await p.evaluate(() => document.fonts.ready)
  const cru = await p.screenshot()
  await sharp(cru).png({ palette: true, colours: 256, quality: 100, dither: 1, effort: 10, compressionLevel: 9 }).toFile(path.join(SAIDA, `torneio-${id}.png`))
  await p.close()
}
await b.close()
