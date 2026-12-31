// showdrez-play: troca o cavalo do Lichess pela coroa do Showdrez nas imagens fora de public/logo/
// (troféus, imagens padrão, ícone de evento, flair do site). Mantém nomes, tamanhos e cores.
// A coroa e o nome Showdrez são marca do Showdrez e NÃO estão sob a AGPL (ver showdrez/LEIA-ME.md).
// Uso: node showdrez/marca/gerar-imagens.mjs  (precisa do puppeteer; rodar na raiz do repositório)
import fs from 'node:fs'
import path from 'node:path'
import os from 'node:os'
import { createRequire } from 'node:module'
const require = createRequire(process.env.PUPPETEER_DE ?? import.meta.url)
const puppeteer = require('puppeteer')

const PUB = path.join(process.cwd(), 'public')
// a mesma coroa de gerar.mjs, em pontos (grade 24x24): corpo e base
const CORPO = [[3, 8], [6, 17], [18, 17], [21, 8], [16.5, 11], [12, 5], [7.5, 11]]
const BASE = [[6, 18], [18, 18], [18, 20], [6, 20]]
const n = v => String(Math.round(v * 100) / 100)
/** `d` da coroa centrada na caixa {x,y,width,height}, ocupando `fator` dela. */
export function coroaEm({ x, y, width, height }, fator = 1) {
  const e = Math.min(width / 18, height / 15) * fator
  const [cx, cy] = [x + width / 2, y + height / 2]
  return [CORPO, BASE].map(pts => 'M' + pts.map(([a, b]) => `${n(cx + (a - 12) * e)} ${n(cy + (b - 12.5) * e)}`).join('L') + 'z').join('')
}

const b = await puppeteer.launch({ headless: true, args: ['--no-sandbox'] })
const p = await b.newPage()

// 1. troféus: o cavalo é o único <path> com stroke; só o desenho muda, cor e contorno ficam
for (const nome of ['gold-1', 'massive', 'silver-1', 'silver-2', 'bronze-2']) {
  const arq = path.join(PUB, `images/trophy/lichess-${nome}.svg`)
  const svg = fs.readFileSync(arq, 'utf8')
  await p.setContent(svg)
  const caixa = await p.evaluate(() => {
    const ps = [...document.querySelectorAll('path[stroke]')]
    if (ps.length !== 1) throw new Error(`esperava 1 path com stroke, achei ${ps.length}`)
    const { x, y, width, height } = ps[0].getBBox()
    return { x, y, width, height }
  })
  fs.writeFileSync(arq, svg.replace(/<path[^>]*\sstroke="[^>]*>/, t => t.replace(/ d="[^"]*"/, ` d="${coroaEm(caixa)}"`)))
}

// 2. imagens geradas
const LARANJA = '#d59020'
const coroa = (w, h, lado, cor) =>
  `<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 ${w} ${h}"><path fill="${cor}" d="${coroaEm({ x: (w - lado) / 2, y: (h - lado) / 2, width: lado, height: lado })}"/></svg>`
async function imagem(arq, w, h, html, fundo = 'transparent') {
  const tmp = path.join(os.tmpdir(), 'showdrez-imagem.html')
  fs.writeFileSync(tmp, `<style>html,body{margin:0;background:${fundo}}svg,img{display:block}</style>${html}`)
  await p.setViewport({ width: w, height: h, deviceScaleFactor: 1 })
  await p.goto(`file://${tmp}`, { waitUntil: 'load' })
  const webp = arq.endsWith('.webp')
  await p.screenshot({ path: path.join(PUB, arq), type: webp ? 'webp' : 'png', ...(webp ? { quality: 95 } : {}), omitBackground: fundo === 'transparent', clip: { x: 0, y: 0, width: w, height: h } })
}
await imagem('images/lichess.event.png', 100, 100, coroa(100, 100, 88, LARANJA))
await imagem('images/placeholder.png', 1024, 1024, coroa(1024, 1024, 680, '#7f7f7f'), '#a0a0a0')
await imagem('images/relay-default.png', 800, 400, coroa(800, 400, 260, LARANJA))
await imagem('images/user-blog-default.png', 800, 500, coroa(800, 500, 320, LARANJA))
await imagem('images/emoji/horsey.webp', 100, 100, coroa(100, 100, 92, LARANJA))
await imagem('flair/img/activity.lichess.webp', 100, 100, coroa(100, 100, 92, LARANJA))
const bronze = fs.readFileSync(path.join(PUB, 'images/trophy/lichess-bronze-2.svg')).toString('base64')
await imagem('images/trophy.event.png', 100, 100, `<img width="100" height="100" src="data:image/svg+xml;base64,${bronze}">`)
await b.close()
console.log('imagens geradas em public/')
