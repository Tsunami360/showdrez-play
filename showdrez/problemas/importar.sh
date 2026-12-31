#!/usr/bin/env bash
# showdrez-play: importa o recorte da base pública de problemas do Lichess (CC0) no Mongo do lila.
#
# Uso (na pasta do compose, ou com COMPOSE_DIR apontando para ela):
#   showdrez/problemas/importar.sh conferir            # só lê: contagens, disco, memória (padrão)
#   showdrez/problemas/importar.sh aplicar ARQ.jsonl   # importa, cria índices e gera as trilhas
#   showdrez/problemas/importar.sh trilhas             # só gera as trilhas de novo (puzzle2_path)
#   showdrez/problemas/importar.sh exportar SAIDA.gz   # mongodump de puzzle2_puzzle + puzzle2_path
#   showdrez/problemas/importar.sh restaurar ARQ.gz    # mongorestore do exportar (é o que roda na KVM)
#   showdrez/problemas/importar.sh voltar              # apaga puzzle2_puzzle e puzzle2_path
#
# 🔴 NA KVM, SÓ "conferir", "restaurar" e "voltar". "aplicar" e "trilhas" rodam no computador local:
# o script oficial das trilhas (cron/mongodb-puzzle-regen-paths.js) derrubou o Mongo por falta de
# memória (OOM, exit 137) no ensaio com 512 MB, o limite da KVM. "trilhas" recusa rodar se o
# contêiner do Mongo tiver limite de memória abaixo de 2 GB (FORCAR=1 passa por cima).
#
# ARQ.jsonl sai de showdrez/problemas/recorte.py. O "aplicar" recusa rodar se puzzle2_puzzle já
# tiver problemas (para não misturar recortes). O "voltar" apaga as duas coleções inteiras: só é
# seguro porque elas estavam vazias antes da importação (conferido na KVM em 31/12/2026).
#
# Para não atrapalhar o resto da máquina, durante a importação o contêiner do Mongo fica limitado
# a LIMITE_CPU núcleos (padrão 0.5) e o processo mongod com prioridade baixa de disco (ionice);
# tudo volta ao normal no fim, mesmo em caso de erro.
#
# Memória (ensaio local de 31/12/2026, Mongo com 512 MB como na KVM): rodando os clientes DENTRO do
# contêiner do Mongo e com a memória padrão de criação de índice (200 MB), o contêiner bateu no
# limite ~800 mil vezes e travou. Por isso: os clientes (mongosh, mongoimport) rodam num contêiner
# à parte, na mesma rede, e a criação de índice fica limitada a MEM_INDICE_MB (padrão 64) durante a
# importação, voltando ao valor anterior no fim.
set -euo pipefail

ACAO=${1:-conferir}
AQUI=$(cd "$(dirname "$0")" && pwd)
COMPOSE_DIR=${COMPOSE_DIR:-.}
LIMITE_CPU=${LIMITE_CPU:-0.5}
DB=${DB:-lichess}

MEM_INDICE_MB=${MEM_INDICE_MB:-64}

dc() { docker compose --project-directory "$COMPOSE_DIR" "$@"; }
CID=$(dc ps -q mongodb)
[ -n "$CID" ] || { echo "contêiner do mongodb não está rodando" >&2; exit 1; }
REDE=$(docker inspect -f '{{range $k, $v := .NetworkSettings.Networks}}{{$k}}{{end}}' "$CID")
IMG=$(docker inspect -f '{{.Image}}' "$CID")
# cliente num contêiner à parte (a memória dele não conta no limite do Mongo)
cliente() { docker run --rm -i --memory 256m --network "$REDE" --entrypoint "$1" "$IMG" "${@:2}"; }
mongo() { cliente mongosh --quiet "mongodb://mongodb/$DB" "$@"; }

conferir() {
  mongo --eval '
    const n = c => db[c].estimatedDocumentCount();
    print("puzzle2_puzzle:", n("puzzle2_puzzle"), " puzzle2_path:", n("puzzle2_path"),
          " puzzle2_round:", n("puzzle2_round"));
    const s = db.stats(1024*1024);
    print("banco", db.getName() + ":", Math.round(s.dataSize), "MB dados,", Math.round(s.storageSize),
          "MB em disco,", Math.round(s.indexSize), "MB de índices");'
  df -h / | tail -1 | awk '{print "disco livre: " $4 " (" $5 " usado)"}'
  awk '/MemAvailable/ {print "memória disponível: " int($2/1024) " MB"}' /proc/meminfo
  docker stats --no-stream --format '{{.Name}} {{.MemUsage}} {{.CPUPerc}}' "$CID"
}

trilhas() {
  local lim
  lim=$(docker inspect -f '{{.HostConfig.Memory}}' "$CID")
  if [ "$lim" != 0 ] && [ "$lim" -lt 2147483648 ] && [ "${FORCAR:-0}" != 1 ]; then
    echo "Mongo com limite de $((lim / 1048576)) MB: as trilhas derrubam o Mongo com 512 MB. Gere no computador local." >&2
    exit 1
  fi
  # gera puzzle2_path com o script oficial do lila (cron/mongodb-puzzle-regen-paths.js)
  local js
  js=$(realpath "${REGEN:-$AQUI/../../cron/mongodb-puzzle-regen-paths.js}")
  docker run --rm --memory 256m --network "$REDE" -v "$js:/regen.js:ro" --entrypoint mongosh "$IMG" \
    --quiet "mongodb://mongodb/$DB" /regen.js
  mongo --eval 'print("trilhas:", db.puzzle2_path.countDocuments({}),
    " temas/aberturas com trilha:", db.puzzle2_path.distinct("theme").length)'
}

limitar() {
  PID=$(docker inspect -f '{{.State.Pid}}' "$CID")
  MEM_INDICE_ANTES=$(mongo --eval 'print(db.adminCommand({getParameter: 1, maxIndexBuildMemoryUsageMegabytes: 1}).maxIndexBuildMemoryUsageMegabytes)')
  mongo --eval "db.adminCommand({setParameter: 1, maxIndexBuildMemoryUsageMegabytes: $MEM_INDICE_MB})" > /dev/null
  docker update --cpus "$LIMITE_CPU" "$CID" > /dev/null
  ionice -c2 -n7 -p "$PID" 2> /dev/null || sudo -n ionice -c2 -n7 -p "$PID" 2> /dev/null || true
  echo "mongo limitado a $LIMITE_CPU CPU, ionice baixo, índice com $MEM_INDICE_MB MB (antes: $MEM_INDICE_ANTES)"
}
soltar() {
  # "docker update --cpus 0" NÃO tira o limite (testado em 31/12/2026): o equivalente a "sem
  # limite" é o número de núcleos da máquina (na KVM, 1)
  docker update --cpus "$(nproc)" "$CID" > /dev/null
  mongo --eval "db.adminCommand({setParameter: 1, maxIndexBuildMemoryUsageMegabytes: $MEM_INDICE_ANTES})" > /dev/null
  ionice -c0 -p "$PID" 2> /dev/null || sudo -n ionice -c0 -p "$PID" 2> /dev/null || true
  echo "mongo sem limite de CPU de novo ($(docker inspect -f '{{.HostConfig.NanoCpus}}' "$CID") nano-CPUs = $(nproc) núcleo(s))"
}

case "$ACAO" in
  conferir) conferir ;;
  trilhas)
    limitar; trap soltar EXIT
    trilhas ;;
  aplicar)
    ARQ=${2:?"uso: $0 aplicar ARQ.jsonl"}
    [ -s "$ARQ" ] || { echo "arquivo vazio ou ausente: $ARQ" >&2; exit 1; }
    JA=$(mongo --eval 'print(db.puzzle2_puzzle.estimatedDocumentCount())')
    [ "$JA" = 0 ] || { echo "puzzle2_puzzle já tem $JA problemas; rode 'voltar' antes" >&2; exit 1; }
    conferir
    limitar; trap soltar EXIT
    echo "importando $(wc -l < "$ARQ") problemas..."
    nice -n 19 ionice -c3 cat "$ARQ" | cliente mongoimport --quiet --uri "mongodb://mongodb/$DB" \
      --collection puzzle2_puzzle --mode insert --numInsertionWorkers 1 --batchSize 500
    echo "índices (os mesmos de bin/mongodb/indexes.js para puzzle2_*)..."
    mongo --eval '
      db.puzzle2_round.createIndex({ p: 1 }, { partialFilterExpression: { t: { $exists: true } } });
      db.puzzle2_round.createIndex({ u: 1, d: -1 }, { partialFilterExpression: { u: { $exists: 1 } } });
      db.puzzle2_puzzle.createIndex({ day: 1 }, { partialFilterExpression: { day: { $exists: true } } });
      db.puzzle2_puzzle.createIndex({ themes: 1, votes: -1 });
      db.puzzle2_puzzle.createIndex({ themes: 1 });
      db.puzzle2_puzzle.createIndex({ users: 1 });
      db.puzzle2_puzzle.createIndex({ opening: 1, votes: -1 }, { partialFilterExpression: { opening: { $exists: 1 } } });
      db.puzzle2_puzzle.createIndex({ tagMe: 1 }, { partialFilterExpression: { tagMe: true } });
      db.puzzle2_path.createIndex({ min: 1, max: -1 });
      print("índices de puzzle2_puzzle:", db.puzzle2_puzzle.getIndexes().length)'
    echo "trilhas..."
    trilhas
    conferir ;;
  exportar)
    SAIDA=${2:?"uso: $0 exportar SAIDA.archive.gz"}
    cliente mongodump --quiet --uri "mongodb://mongodb/$DB" --collection puzzle2_puzzle --archive --gzip > "$SAIDA.p"
    cliente mongodump --quiet --uri "mongodb://mongodb/$DB" --collection puzzle2_path --archive --gzip > "$SAIDA.t"
    tar -cf "$SAIDA" -C "$(dirname "$SAIDA")" "$(basename "$SAIDA").p" "$(basename "$SAIDA").t"
    rm -f "$SAIDA.p" "$SAIDA.t"
    ls -la "$SAIDA"; sha256sum "$SAIDA" ;;
  restaurar)
    ARQ=${2:?"uso: $0 restaurar ARQ (saída do exportar)"}
    JA=$(mongo --eval 'print(db.puzzle2_puzzle.estimatedDocumentCount() + db.puzzle2_path.estimatedDocumentCount())')
    [ "$JA" = 0 ] || { echo "puzzle2_puzzle/puzzle2_path já têm $JA documentos; rode 'voltar' antes" >&2; exit 1; }
    conferir
    limitar; trap soltar EXIT
    for parte in p t; do
      nice -n 19 ionice -c3 tar -xOf "$ARQ" "$(basename "$ARQ").$parte" | cliente mongorestore --quiet \
        --uri "mongodb://mongodb/" --archive --gzip --numInsertionWorkersPerCollection 1
    done
    # o lila guarda no Mongo as contagens por tema e por abertura (coleção cache, 25 h); calculadas
    # com a coleção vazia, ficariam em 0. Apagando, ele recalcula ao reiniciar.
    mongo --eval 'print("cache de contagens apagado:", db.cache.deleteMany({_id: /^puzzle:/}).deletedCount)'
    mongo --eval 'print("problemas:", db.puzzle2_puzzle.estimatedDocumentCount(), " trilhas:",
      db.puzzle2_path.estimatedDocumentCount(), " índices:", db.puzzle2_puzzle.getIndexes().length,
      "+", db.puzzle2_path.getIndexes().length)'
    conferir ;;
  voltar)
    mongo --eval 'print("apagando puzzle2_puzzle (" + db.puzzle2_puzzle.estimatedDocumentCount() +
      ") e puzzle2_path (" + db.puzzle2_path.estimatedDocumentCount() + ")");
      db.puzzle2_puzzle.drop(); db.puzzle2_path.drop();
      print("cache de contagens apagado:", db.cache.deleteMany({_id: /^puzzle:/}).deletedCount); print("feito")' ;;
  *) echo "uso: $0 [conferir|aplicar ARQ.jsonl|trilhas|exportar SAIDA|restaurar ARQ|voltar]" >&2; exit 2 ;;
esac
