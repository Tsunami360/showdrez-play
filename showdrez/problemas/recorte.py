#!/usr/bin/env python3
# showdrez-play: escolhe um recorte da base pública de problemas do Lichess (CC0,
# https://database.lichess.org/#puzzles) e converte para o formato do lila (puzzle2_puzzle),
# em JSON de uma linha por problema, para o mongoimport.
#
# Uso: zstd -dc lichess_db_puzzle.csv.zst | python3 recorte.py SAIDA.jsonl [META]
#
# Critério (ordem):
#   1. qualidade: Popularity >= 80, NbPlays >= 100, RatingDeviation <= 100;
#   2. cobertura: cada tema com pelo menos MIN_TEMA problemas e cada abertura com pelo menos
#      MIN_ABERTURA (ou todos os que houver, se forem menos);
#   3. o restante até a META, distribuído pelas faixas de rating de 100 em 100 na mesma
#      proporção da base, preferindo os mais jogados.
import csv, json, sys, random
from collections import defaultdict

saida = sys.argv[1]
META = int(sys.argv[2]) if len(sys.argv) > 2 else 400_000
MIN_TEMA, MIN_ABERTURA = 2500, 150
random.seed(20261231)

# PuzzleId,FEN,Moves,Rating,RatingDeviation,Popularity,NbPlays,Themes,GameUrl,OpeningTags
linhas = []  # (rating, plays, temas, aberturas, linha_csv)
total = 0
leitor = csv.reader(sys.stdin)
cab = next(leitor)
assert cab[:3] == ['PuzzleId', 'FEN', 'Moves'], cab
for row in leitor:
    total += 1
    try:
        rating, rd, pop, plays = int(row[3]), int(row[4]), int(row[5]), int(row[6])
    except ValueError:
        continue
    if pop < 80 or plays < 100 or rd > 100:
        continue
    linhas.append((rating, plays, row[7].split(), row[9].split() if len(row) > 9 else [], row))
print(f"base: {total} problemas; passam no filtro de qualidade: {len(linhas)}", file=sys.stderr)

escolhidos = set()
por_tema, por_abertura = defaultdict(list), defaultdict(list)
for i, (_, plays, temas, aberturas, _) in enumerate(linhas):
    for t in temas: por_tema[t].append(i)
    for o in aberturas: por_abertura[o].append(i)
for grupo, minimo in ((por_tema, MIN_TEMA), (por_abertura, MIN_ABERTURA)):
    for idx in grupo.values():
        idx.sort(key=lambda i: -linhas[i][1])
        escolhidos.update(idx[:minimo])
print(f"cobertura: {len(por_tema)} temas, {len(por_abertura)} aberturas -> {len(escolhidos)} problemas", file=sys.stderr)

faixas = defaultdict(list)
for i, l in enumerate(linhas):
    if i not in escolhidos: faixas[l[0] // 100].append(i)
falta = max(0, META - len(escolhidos))
resto = sum(len(v) for v in faixas.values())
for f, idx in faixas.items():
    quota = round(falta * len(idx) / resto) if resto else 0
    idx.sort(key=lambda i: -linhas[i][1])
    escolhidos.update(idx[:quota])
print(f"recorte final: {len(escolhidos)} problemas", file=sys.stderr)

def game_id(url):
    # https://lichess.org/game/AbCdEfGh/black#33, https://lichess.org/AbCdEfGh#33 (formato antigo)
    resto = url.split('lichess.org/')[1]
    if resto.startswith('game/'): resto = resto[5:]
    gid = resto[:8]
    assert len(gid) == 8 and gid.isalnum(), url
    return gid

temas_finais, aberturas_finais = defaultdict(int), defaultdict(int)
with open(saida, 'w') as out:
    for i in sorted(escolhidos):
        rating, plays, temas, aberturas, row = linhas[i]
        doc = {
            '_id': row[0], 'gameId': game_id(row[8]), 'fen': row[1], 'line': row[2],
            'glicko': {'r': float(rating), 'd': float(int(row[4])), 'v': 0.09},
            'plays': plays, 'vote': int(row[5]) / 100.0, 'themes': temas,
        }
        if aberturas: doc['opening'] = aberturas
        for t in temas: temas_finais[t] += 1
        for o in aberturas: aberturas_finais[o] += 1
        out.write(json.dumps(doc, separators=(',', ':')) + '\n')
r = sorted(linhas[i][0] for i in escolhidos)
print(f"temas no recorte: {len(temas_finais)} (menor: {min(temas_finais.values())}); "
      f"aberturas: {len(aberturas_finais)}; rating min/mediana/max: {r[0]}/{r[len(r)//2]}/{r[-1]}", file=sys.stderr)
