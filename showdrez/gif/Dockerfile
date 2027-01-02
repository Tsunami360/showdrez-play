# showdrez-play: o lila-gif (github.com/lichess-org/lila-gif, AGPL-3.0) com a nossa mudança (showdrez.patch):
# cada tema é carregado só quando pedido, em vez dos 240 de uma vez, e as siglas MI, MF, MN… saem em dourado.
# cartao.rs: cartão 1200×630 do link da partida (POST /cartao.jpg). Letra Montserrat, licença OFL (fontes/OFL.txt).
# temas.rs e temas/: tabuleiros e peças do site, prontos para o cartão (feitos por temas.mjs).
# docker build -t showdrez-play-gif:<tag> showdrez/gif
FROM rust:1-trixie@sha256:6b610a3d7898d4531aee71ec90b7ac072f128c323e5719af8ff8a97fd1fbe663 AS build
WORKDIR /app
RUN git init -q && git fetch -q --depth 1 https://github.com/lichess-org/lila-gif.git d2665934f2467e570ccc325e943bcecc0a72fe3b && git checkout -q FETCH_HEAD
COPY showdrez.patch /tmp/
RUN git apply --check /tmp/showdrez.patch && git apply /tmp/showdrez.patch
COPY cartao.rs temas.rs src/
COPY temas temas
COPY fontes/*.ttf theme/font/
ENV CARGO_BUILD_JOBS=3
RUN cargo test --locked && cargo build --release --locked

FROM debian:trixie-slim
COPY --from=build /app/target/release/lila-gif /usr/local/bin/lila-gif
COPY --from=build /app/LICENSE /usr/share/doc/lila-gif/LICENSE
COPY fontes/OFL.txt /usr/share/doc/lila-gif/OFL-Montserrat.txt
USER 1001:1001
ENTRYPOINT ["/usr/local/bin/lila-gif"]
CMD ["--bind", "0.0.0.0:6175"]
