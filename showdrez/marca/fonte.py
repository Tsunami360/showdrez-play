#!/usr/bin/env python3
# showdrez-play: troca o glifo "logo" (U+E07A, cavalo do Lichess) da fonte de ícones pela coroa do
# Showdrez, na fonte de origem (.sfd) e nas geradas (.ttf, .woff2). Idempotente.
# Precisa de fonttools e brotli. Uso: python3 showdrez/marca/fonte.py  (na raiz do repositório)
import re, pathlib
from fontTools.ttLib import TTFont
from fontTools.pens.ttGlyphPen import TTGlyphPen
DIR = pathlib.Path("public/font")
# a mesma coroa de gerar.mjs (grade 24x24), y para cima, caixa de 512 (de -32 a 480), sentido horário
E = 22
FORMAS = [[(3, 8), (7.5, 11), (12, 5), (16.5, 11), (21, 8), (18, 17), (6, 17)], [(6, 18), (18, 18), (18, 20), (6, 20)]]
pts = [[(round(256 + (x - 12) * E), round(224 - (y - 12.5) * E)) for x, y in f] for f in FORMAS]

sfd = DIR / "lichess.sfd"
s = sfd.read_text()
linhas = []
for f in pts:
    n = len(f)
    linhas.append(f"{f[0][0]} {f[0][1]} m 1,0,1")
    linhas += [f" {x} {y} l 1,{i % n},{(i + 1) % n}" for i, (x, y) in enumerate(f[1:] + f[:1], 1)]
novo, k = re.subn(r"(StartChar: logo\n.*?SplineSet\n).*?(EndSplineSet)", lambda m: m[1] + "\n".join(linhas) + "\n" + m[2], s, count=1, flags=re.S)
assert k == 1
sfd.write_text(novo)

for nome in ("lichess.ttf", "lichess.woff2"):
    fonte = TTFont(DIR / nome, recalcTimestamp=False)
    g = fonte.getBestCmap()[0xE07A]
    pen = TTGlyphPen(None)
    for f in pts:
        pen.moveTo(f[0]); [pen.lineTo(p) for p in f[1:]]; pen.closePath()
    fonte["glyf"][g] = pen.glyph()
    larg = fonte["hmtx"][g][0]
    fonte["hmtx"][g] = (larg, min(x for f in pts for x, _ in f))
    fonte.save(DIR / nome)
print("glifo logo = coroa em", DIR)
