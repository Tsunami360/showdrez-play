#!/bin/bash
# Gera /opt/showdrez-play/conf/lila.conf a partir do modelo, com segredos aleatórios
# criados AQUI no servidor. Nada é impresso. Não sobrescreve um lila.conf existente
# (trocar o bpass depois invalidaria todas as senhas das contas).
set -euo pipefail
D=/opt/showdrez-play/conf
[ -e "$D/lila.conf" ] && { echo "lila.conf já existe — não mexo"; exit 1; }
umask 077
cp "$D/lila.conf.modelo" "$D/lila.conf.tmp"
# bpass: chave de 16 bytes em base64 (mesmo formato do exemplo do lila)
sed -i "s|__SEGREDO_2__|$(openssl rand -base64 16)|" "$D/lila.conf.tmp"
for n in 1 3 4 5 6 7 8 9 10; do
  sed -i "s|__SEGREDO_${n}__|$(openssl rand -hex 32)|" "$D/lila.conf.tmp"
done
grep -q "__SEGREDO_[0-9]" "$D/lila.conf.tmp" && { echo "sobrou marcador"; exit 1; }
mv "$D/lila.conf.tmp" "$D/lila.conf"
chmod 600 "$D/lila.conf"
echo "lila.conf gerado ($(grep -c 'secret\|token\|Key' "$D/lila.conf") linhas de segredo), permissão $(stat -c %a "$D/lila.conf")"
