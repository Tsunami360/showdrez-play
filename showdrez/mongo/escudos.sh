#!/usr/bin/env bash
# showdrez-play: grade dos torneios de escudo (coleção showdrez_escudo). O lila lê a grade a cada
# minuto: nada aqui pede reinício, e o torneio já marcado muda de data SEM mudar de link.
# Torneio começado, ou a menos de 2 minutos de começar, nunca é alterado. Horários de Brasília.
#
# Uso (na pasta do compose, ou com COMPOSE_DIR apontando para ela):
#   escudos.sh ver                                     # grade e torneios marcados (padrão)
#   escudos.sh criar                                   # grava a grade inicial (só o que faltar)
#   escudos.sh remarcar  bullet 2027-02 20 19:00       # só naquele mês: dia 20, às 19h
#   escudos.sh normal    bullet 2027-02                # desfaz a exceção daquele mês
#   escudos.sh pular     bullet 2027-07                # não haverá naquele mês
#   escudos.sh todo-mes  bullet 10 20:30               # muda o dia e a hora de todos os meses
#   escudos.sh duracao   bullet 90                     # minutos
#   escudos.sh pausar|retomar bullet                   # para de criar (o já marcado continua)
# Modalidades: bullet, blitz, rapid
set -euo pipefail
erro() { echo "$1" >&2; sed -n '6,15p' "$0" >&2; exit 2; }
ACAO=${1:-ver}; QUAL=${2:-}; A=${3:-}; B=${4:-}; C=${5:-}
mes()  { [[ "$1" =~ ^20[0-9]{2}-(0[1-9]|1[0-2])$ ]] || erro "mês inválido: '$1' (use AAAA-MM)"; }
dia()  { [[ "$1" =~ ^([1-9]|[12][0-9]|3[01])$ ]] || erro "dia inválido: '$1'"; }
hora() { [[ "$1" =~ ^([01][0-9]|2[0-3]):[0-5][0-9]$ ]] || erro "hora inválida: '$1' (use HH:MM)"; }
case "$ACAO" in ver|criar) ;; *) [[ "$QUAL" =~ ^(bullet|blitz|rapid)$ ]] || erro "modalidade inválida: '$QUAL'" ;; esac
case "$ACAO" in
  ver) JS="" ;;
  criar) JS='
    [ { _id: "bullet", nome: "Bullet", ativo: true, dia: 15, hora: "20:00", minutos: 60, limite: 60, incremento: 0 },
      { _id: "blitz", nome: "Blitz", ativo: true, dia: 16, hora: "20:00", minutos: 90, limite: 180, incremento: 2 },
      { _id: "rapid", nome: "Rápida", ativo: true, dia: 17, hora: "20:00", minutos: 120, limite: 600, incremento: 0 }
    ].forEach(g => { const { _id, ...resto } = g; c.updateOne({ _id }, { $setOnInsert: resto }, { upsert: true }); });' ;;
  remarcar) mes "$A"; dia "$B"; hora "$C"; JS="muda({ \$set: { 'meses.$A': { dia: $B, hora: '$C' } } });" ;;
  normal) mes "$A"; JS="muda({ \$unset: { 'meses.$A': 1 } });" ;;
  pular) mes "$A"; JS="muda({ \$set: { 'meses.$A': { pular: true } } });" ;;
  todo-mes) dia "$A"; hora "$B"; JS="muda({ \$set: { dia: $A, hora: '$B' } });" ;;
  duracao) [[ "$A" =~ ^[0-9]{2,3}$ ]] && ((10#$A >= 10 && 10#$A <= 720)) || erro "duração inválida: '$A'"
    JS="muda({ \$set: { minutos: $((10#$A)) } });" ;;
  pausar) JS="muda({ \$set: { ativo: false } });" ;;
  retomar) JS="muda({ \$set: { ativo: true } });" ;;
  *) erro "ação desconhecida: $ACAO" ;;
esac
cd "${COMPOSE_DIR:-.}"
docker compose exec -T mongodb mongosh --quiet lichess --eval "
const c = db.showdrez_escudo;
const muda = op => { if (!c.updateOne({ _id: '$QUAL' }, op).matchedCount) { print('modalidade fora da grade: $QUAL'); quit(1); } };
$JS
c.find().sort({ dia: 1 }).forEach(g => print(
  g.nome + ': ' + (g.ativo ? '' : 'PAUSADO, ') + 'todo dia ' + g.dia + ' às ' + g.hora + ', ' + g.limite / 60 + '+' + g.incremento + ', ' + g.minutos + ' min' +
  Object.entries(g.meses || {}).map(([m, e]) => ' | ' + m + ': ' + (e.pular ? 'não haverá' : 'dia ' + e.dia + ' às ' + e.hora)).join('')));
print('marcados:');
db.tournament2.find({ 'schedule.freq': 'shield', status: 10 }).sort({ startsAt: 1 }).forEach(t => print(
  '  ' + t.name + ' | ' + t.startsAt.toLocaleString('pt-BR', { timeZone: 'America/Sao_Paulo' }) + ' | https://showdrez.com/tournament/' + t._id));
"
[ "$ACAO" = ver ] || echo "(o site aplica a mudança em até 1 minuto; rode 'escudos.sh ver' para conferir)"
