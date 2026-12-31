#!/usr/bin/env python3
# showdrez-play: troca "Lichess" por "Showdrez" (e lichess.org por showdrez.com) nos textos
# em português (translation/dest/*/pt-BR.xml). Só o conteúdo das strings, nunca os comentários.
# Pula as áreas escondidas do menu e os textos que descrevem fatos do próprio Lichess.
# Idempotente. Uso: python3 showdrez/traducoes-showdrez.py [--conferir]
import re, sys, pathlib
PULA_AREAS = {"faq", "contact", "patron", "lag", "app", "streamer", "broadcast"}
PULA_CHAVES = {"lichessPatronInfo", "lichessDbExplanation", "moreChessEnginesCreatedByTheLichessCommunity"}
conferir = "--conferir" in sys.argv
raiz = pathlib.Path(__file__).resolve().parent.parent / "translation" / "dest"
def troca(txt):
    # endereços do site (menos o blog do Lichess, que não existe aqui)
    txt = re.sub(r"https://lichess\.org(?!/blog)", "https://showdrez.com", txt)
    txt = re.sub(r"(?<![/@\w.-])lichess\.org(?![\w/-])", "showdrez.com", txt)
    # a palavra (também no fim de frase), sem tocar em lichess.org, //lichess..., lichess-...
    txt = re.sub(r"(?<![/@\w.-])[Ll]ichess(?![\w/-]|\.\w)", "Showdrez", txt)
    return txt
total = 0
for arq in sorted(raiz.glob("*/pt-BR.xml")):
    if arq.parent.name in PULA_AREAS: continue
    s = arq.read_text(encoding="utf-8")
    def elem(m):
        global total
        abre, corpo, fecha = m.group(1), m.group(3), m.group(4)
        nome = re.search(r'name="([^"]+)"', abre)
        if nome and nome.group(1) in PULA_CHAVES: return m.group(0)
        novo = troca(corpo)
        if novo != corpo: total += 1
        return abre + novo + fecha
    # <string ...>corpo</string> e <item ...>corpo</item> (plurais)
    novo_s = re.sub(r'(<(string|item)\b[^>]*>)(.*?)(</\2>)', elem, s, flags=re.S)
    if novo_s != s and not conferir:
        arq.write_text(novo_s, encoding="utf-8")
print(("mudariam" if conferir else "mudadas") + f": {total} strings")
