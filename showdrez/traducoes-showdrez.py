#!/usr/bin/env python3
# showdrez-play: troca "Lichess" por "Showdrez" (e lichess.org por showdrez.com) nas traduções:
# a fonte em inglês (translation/source) e todos os idiomas (translation/dest). Só o conteúdo das
# strings, nunca os comentários. Também acrescenta as strings em pt-BR que faltavam e que caíam no
# inglês com o nome do Lichess. Idempotente: depois de juntar uma versão nova do Lichess, em caso de
# conflito em translation/, fique com a versão deles e rode este script de novo.
# Uso: python3 showdrez/traducoes-showdrez.py [--conferir]
import re, sys, pathlib
# páginas que não existem aqui (redirecionam para o Sobre): os textos descrevem o próprio Lichess
PULA_AREAS = {"faq", "lag"}
# fatos sobre o Lichess; nenhuma tela do Showdrez mostra estes textos
PULA_CHAVES = {"lichessPatronInfo", "lichessDbExplanation", "moreChessEnginesCreatedByTheLichessCommunity",
               "officialNonProfit", "lichessIsRegisteredWith", "serversAndDeveloper", "noPatronFeatures",
               "donateCharity", "donateYouPlayedMinutes", "donateUptimeCosts", "donateInThoseMinutes",
               "monetiseNotInterested", "buyingLichess", "monetizing", "asFreeAsLichess"}
FALTAVAM = {
    "onboarding": {"welcomeToLichessX": "Este é o Showdrez, %s!"},
    "study": {"loadGameFromTheWebText": "Cole o endereço de uma partida&lt;br&gt;para carregar os lances no capítulo."},
    "recap": {"shareableTitleLichess": "Meu %s no Showdrez"},
    "arena": {
        "monthly": "Mensal", "weekly": "Semanal", "daily": "Diário", "marathon": "Maratona", "eliteArena": "Arena Elite",
        "allowBotAccountsDescription": "Permita que &lt;a href='%s' target='_blank'&gt;bots&lt;/a&gt; entrem no torneio e joguem com seus programas de xadrez. Isso costuma afastar jogadores humanos.",
    },
    "site": {
        "joined": "Entrou", "xGamesXRated": "%1$s (%2$s valendo pontos)", "timeSpentPlaying": "Tempo jogando",
        "yourScoreLabel": "Sua pontuação", "hyperBullet": "HyperBullet", "superBlitz": "SuperBlitz",
        # plural: (um, vários)
        "nbRatedGames": ("%s partida valendo pontos", "%s partidas valendo pontos"),
    },
    "ublog": {"opinionsExpressedByContributorsAreTheirOwn": "As opiniões são de quem escreve, não do Showdrez."},
}
# erros da tradução pt-BR deles que aparecem nos torneios: (trecho errado, trecho certo)
CORRIGE = {"site": [
    ('<plurals name="nbDays">\n    <item quantity="one">%s dias</item>',
     '<plurals name="nbDays">\n    <item quantity="one">%s dia</item>'),
    ('≥ %s jogos valendo pontos</item>\n    <item quantity="other">', '≥ %s partida valendo pontos</item>\n    <item quantity="other">'),
    ('<item quantity="other">≥ %s jogos valendo', '<item quantity="other">≥ %s partidas valendo'),
    ("≥ %1$s partida %2$s valendo", "≥ %1$s partida de %2$s valendo"),
    ("≥ %1$s %2$s partidas valendo", "≥ %1$s partidas de %2$s valendo"),
]}
conferir = "--conferir" in sys.argv
raiz = pathlib.Path(__file__).resolve().parent.parent / "translation"
def troca(txt):
    # re.ASCII: em muitos idiomas o sufixo vem colado (lichess.orgia, lichess.org에)
    # endereços do site (menos o blog do Lichess, que não existe aqui)
    txt = re.sub(r"https?://(www\.)?lichess\.org(?!/blog)", "https://showdrez.com", txt, flags=re.I | re.A)
    txt = re.sub(r"(?<![/@\w.])lichess\.org(?!/blog)", "showdrez.com", txt, flags=re.I | re.A)
    # a palavra, também com sufixo (finlandês, turco...), sem tocar em endereços
    return re.sub(r"(?<![/@\w.])lichess(?!\.[a-z]|[/_])", "Showdrez", txt, flags=re.I | re.A)
total = 0
arqs = [(a.stem, a) for a in sorted((raiz / "source").glob("*.xml"))]
arqs += [(a.parent.name, a) for a in sorted((raiz / "dest").glob("*/*.xml"))]
for area, arq in arqs:
    if area in PULA_AREAS: continue
    s = arq.read_text(encoding="utf-8")
    def elem(m):
        global total
        abre, corpo, fecha = m.group(1), m.group(4), m.group(5)
        if m.group(3) in PULA_CHAVES: return m.group(0)
        novo = troca(corpo)
        if m.group(3) == "conclusionText": # o convite para um artigo do blog do Lichess
            novo = re.sub(r"&lt;br&gt;(?:(?!&lt;br&gt;).)*lichess\.org/blog.*", "", novo, flags=re.S)
        if novo != corpo: total += 1
        return abre + novo + fecha
    novo_s = re.sub(r'(<(string|plurals)\b[^>]*?\bname="([^"]+)"[^>]*>)(.*?)(</\2>)', elem, s, flags=re.S)
    if arq.name == "pt-BR.xml":
        for nome, texto in FALTAVAM.get(area, {}).items():
            if f'name="{nome}"' not in novo_s:
                if isinstance(texto, tuple):
                    um, varios = texto
                    item = (f'  <plurals name="{nome}">\n    <item quantity="one">{um}</item>\n'
                            f'    <item quantity="other">{varios}</item>\n  </plurals>\n')
                else:
                    item = f'  <string name="{nome}">{texto}</string>\n'
                novo_s = novo_s.replace("</resources>", item + "</resources>"); total += 1
        for errado, certo in CORRIGE.get(area, []):
            if errado in novo_s:
                novo_s = novo_s.replace(errado, certo); total += 1
    if novo_s != s and not conferir:
        arq.write_text(novo_s, encoding="utf-8")
print(("mudariam" if conferir else "mudadas") + f": {total} strings")
