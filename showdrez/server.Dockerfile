# showdrez-play — imagem do servidor (lila com as mudanças do Showdrez).
# Mesmo formato da imagem oficial ghcr.io/lichess-org/lila-server
# (.github/workflows/server.yml + .github/workflows/docker/lila.Dockerfile do lila).
# Construir a partir da RAIZ do repositório:
#   docker build -f showdrez/server.Dockerfile -t showdrez-play-server .

FROM eclipse-temurin:21-jdk AS build
ARG SBT_VERSION=2.1.4
ARG SBT_SHA256=1b767fcb1627d05eb1ede04f2287b182ba053d17f1b4f768e14c8cc0e2d85405
RUN apt-get update && apt-get install -y --no-install-recommends curl ca-certificates git \
 && rm -rf /var/lib/apt/lists/* \
 && curl -fsSL -o /tmp/sbt.tgz "https://github.com/sbt/sbt/releases/download/v${SBT_VERSION}/sbt-${SBT_VERSION}.tgz" \
 && echo "${SBT_SHA256}  /tmp/sbt.tgz" | sha256sum -c - \
 && tar -xzf /tmp/sbt.tgz -C /opt && rm /tmp/sbt.tgz
ENV PATH="/opt/sbt/bin:${PATH}"
WORKDIR /src
COPY . .
# conf/version.conf vem do commit (gerado fora, por showdrez/build.sh, igual ao CI do lila)
RUN --mount=type=cache,target=/root/.cache \
    --mount=type=cache,target=/root/.ivy2 \
    --mount=type=cache,target=/root/.sbt \
    ./lila.sh -Depoll=true stage \
 && cp LICENSE COPYING.md README.md target/universal/stage/ \
 && cp showdrez/LEIA-ME.md target/universal/stage/SHOWDREZ.md \
 && cp showdrez/commit.txt target/universal/stage/commit.txt

FROM eclipse-temurin:21-jre
WORKDIR /lila
COPY --from=build /src/target/universal/stage/ .
# a pasta conf/ inteira, como na imagem oficial (base.conf, rotas, logger.dev.xml, version.conf)
COPY --from=build /src/conf/ conf/
COPY --from=build /src/conf/application.conf.default conf/application.conf
RUN chmod +x bin/lila
CMD ["bin/lila", "-Dconfig.file=conf/application.conf"]
