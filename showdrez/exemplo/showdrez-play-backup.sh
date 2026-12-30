#!/bin/bash
# Backup diário do MongoDB do showdrez-play: dump compactado, 7 dias de retenção,
# FORA dos volumes do Docker (/opt/showdrez-play-backup, só root).
set -euo pipefail
DESTINO=/opt/showdrez-play-backup
ARQ="$DESTINO/lila-$(date -u +%Y-%m-%d).archive.gz"
TMP="$ARQ.parcial"
cd /opt/showdrez-play
umask 077
docker compose exec -T mongodb mongodump --archive --gzip --quiet > "$TMP"
# um dump vazio ou truncado não substitui o de ontem
[ -s "$TMP" ] || { echo "dump vazio"; rm -f "$TMP"; exit 1; }
mv "$TMP" "$ARQ"
find "$DESTINO" -maxdepth 1 -name 'lila-*.archive.gz' -mtime +7 -delete
echo "backup ok: $ARQ ($(du -h "$ARQ" | cut -f1)); guardados: $(ls "$DESTINO"/lila-*.archive.gz | wc -l)"
