#!/usr/bin/env bash
# showdrez-play: tira as contas de sistema sem uso das listas públicas
# ("Jogadores ativos", busca, online), desativando-as (enabled: false).
#
# Fica de fora a conta "lichess": ela remete as mensagens do sistema e o lila a
# marca como online no código. Some de "Jogadores ativos" sozinha quando 10
# jogadores reais tiverem ao menos uma partida.
#
# Por que é seguro: o lila procura estas contas por id sem olhar "enabled"
# (ReportApi.automodReporter, IrwinApi, KaladinApi usam userApi.byId), e elas
# não têm senha nem sessão. Nada é apagado.
#
# Uso (na pasta do compose, ou com COMPOSE_DIR):
#   contas-sistema-ocultar.sh conferir   # só lê (padrão)
#   contas-sistema-ocultar.sh aplicar    # enabled: false nas 6 contas
#   contas-sistema-ocultar.sh voltar     # enabled: true de novo
# Idempotente. Também apaga o cache da lista "Jogadores ativos" no Mongo; a lista
# muda quando o lila recalcular (na hora, se o lila for reiniciado ou recriado).
set -euo pipefail
ACAO=${1:-conferir}
case "$ACAO" in conferir|aplicar|voltar) ;; *) echo "uso: $0 [conferir|aplicar|voltar]" >&2; exit 2 ;; esac
cd "${COMPOSE_DIR:-.}"
docker compose exec -T mongodb mongosh --quiet lichess --eval "
const ids = ['ai', 'broadcaster', 'openingexplorer', 'irwin', 'kaladin', 'watcherbot'];
const acao = '$ACAO';
const comSenha = db.user4.countDocuments({ _id: { \$in: ids }, bpass: { \$exists: true } });
if (comSenha) { print('PARADO: ' + comSenha + ' conta(s) da lista têm senha; não são as contas de sistema esperadas'); quit(1); }
if (acao === 'aplicar') db.user4.updateMany({ _id: { \$in: ids } }, { \$set: { enabled: false } });
if (acao === 'voltar') db.user4.updateMany({ _id: { \$in: ids } }, { \$set: { enabled: true } });
// cache da lista Jogadores ativos (o lila recalcula sozinho; sem ele a mudança leva até 74 min)
if (acao !== 'conferir') db.cache.deleteMany({ _id: { \$in: ['user:top:nbGame', 'user:top:nbGame:'] } });
db.user4.find({ _id: { \$in: ids.concat(['lichess']) } }, { enabled: 1 }).forEach(u => print(u._id + ': ' + (u.enabled ? 'ativa' : 'desativada')));
"
