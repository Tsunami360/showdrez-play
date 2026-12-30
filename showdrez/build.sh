#!/usr/bin/env bash
# showdrez-play: constrói as duas imagens (servidor e assets) a partir da raiz do repositório.
# Uso: showdrez/build.sh [servidor|assets|todos]   (pesado: rode um de cada vez em máquina pequena)
set -euo pipefail
cd "$(dirname "$0")/.."
# igual ao CI do lila: versão do servidor e commit.txt saem do git
TZ=UTC git log -1 --date=iso-strict-local --pretty='format:app.version.commit = "%H"%napp.version.date = "%ad"' > conf/version.conf
git log -n 1 --pretty=oneline > showdrez/commit.txt
TAG=$(git rev-parse --short HEAD)
qual=${1:-todos}
if [[ $qual == servidor || $qual == todos ]]; then
  DOCKER_BUILDKIT=1 docker build -f showdrez/server.Dockerfile -t showdrez-play-server:"$TAG" -t showdrez-play-server:local .
fi
if [[ $qual == assets || $qual == todos ]]; then
  DOCKER_BUILDKIT=1 docker build -f showdrez/assets.Dockerfile -t showdrez-play-assets:"$TAG" -t showdrez-play-assets:local .
fi
