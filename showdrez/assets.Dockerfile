# showdrez-play — imagem dos assets (CSS/JS/imagens, com os temas do Showdrez).
# Mesmo formato da imagem oficial ghcr.io/lichess-org/lila-assets
# (.github/workflows/assets.yml + .github/workflows/docker/assets.Dockerfile do lila).
# Construir a partir da RAIZ do repositório:
#   docker build -f showdrez/assets.Dockerfile -t showdrez-play-assets .

FROM node:24.20.0-bookworm AS build
RUN apt-get update && apt-get install -y --no-install-recommends git && rm -rf /var/lib/apt/lists/* \
 && corepack enable
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.local/share/pnpm/store \
    corepack install && pnpm install --frozen-lockfile \
 && ./ui/build --no-install -p \
 && mkdir -p /assets/public \
 && mv public/compiled public/css public/hashed public/npm /assets/public/ \
 && cp -p LICENSE COPYING.md README.md /assets/ \
 && cp showdrez/LEIA-ME.md /assets/SHOWDREZ.md \
 && cp showdrez/commit.txt /assets/commit.txt

FROM nginx:alpine
WORKDIR /usr/share/nginx/html
COPY --from=build /assets/ /usr/share/nginx/html
COPY public/ /usr/share/nginx/html/public
COPY --from=build /assets/public/ /usr/share/nginx/html/public
