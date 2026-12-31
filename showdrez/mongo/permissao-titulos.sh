#!/usr/bin/env bash
# showdrez-play: dá (ou tira) a permissão de analisar pedidos de título (ROLE_TITLE_REQUEST)
# a uma conta. Idempotente: rodar de novo não duplica nada.
#
# Uso (na pasta do compose, ou com COMPOSE_DIR apontando para ela):
#   showdrez/mongo/permissao-titulos.sh conferir [conta]   # só lê (padrão)
#   showdrez/mongo/permissao-titulos.sh dar      [conta]
#   showdrez/mongo/permissao-titulos.sh tirar    [conta]
# Conta padrão: showdrez. O lila guarda as permissões no campo roles da coleção user4.
set -euo pipefail

ACAO=${1:-conferir}
CONTA=${2:-showdrez}
case "$ACAO" in conferir|dar|tirar) ;; *) echo "uso: $0 [conferir|dar|tirar] [conta]" >&2; exit 2 ;; esac
[[ "$CONTA" =~ ^[a-z0-9_-]{2,30}$ ]] || { echo "conta inválida: $CONTA" >&2; exit 2; }

cd "${COMPOSE_DIR:-.}"
docker compose exec -T mongodb mongosh --quiet lichess --eval "
const conta = '$CONTA', papel = 'ROLE_TITLE_REQUEST', acao = '$ACAO';
const u = db.user4.findOne({ _id: conta }, { roles: 1 });
if (!u) { print('conta não encontrada: ' + conta); quit(1); }
if (acao === 'dar') db.user4.updateOne({ _id: conta }, { \$addToSet: { roles: papel } });
if (acao === 'tirar') db.user4.updateOne({ _id: conta }, { \$pull: { roles: papel } });
const depois = db.user4.findOne({ _id: conta }, { roles: 1 }).roles || [];
print(conta + ': ' + (depois.includes(papel) ? 'TEM' : 'não tem') + ' ' + papel + ' | papéis: ' + JSON.stringify(depois));
"
