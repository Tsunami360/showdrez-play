# showdrez-play

**showdrez-play** é uma versão modificada do **[lila](https://github.com/lichess-org/lila)**, o
servidor do [Lichess](https://lichess.org), usada pelo Showdrez em https://showdrez.com.

Todo o mérito do servidor de xadrez é do Lichess e de seus colaboradores. O Lichess é software
livre, sem anúncios e sem fins lucrativos; considere [apoiá-lo](https://lichess.org/patron).

## Licença

O lila é distribuído sob a **GNU Affero General Public License v3.0 ou posterior (AGPL-3.0)**,
e esta versão modificada também: veja [`LICENSE`](../LICENSE) e [`COPYING.md`](../COPYING.md),
que valem para todo este repositório, inclusive as exceções de licença dos assets (imagens,
sons, peças e tabuleiros, alguns sob CC BY-NC-SA e outras licenças), descritas em `COPYING.md`.

O código-fonte completo e correspondente ao que roda em showdrez.com é este repositório: a árvore
do lila no commit de origem, mais os commits `showdrez: …` por cima dele.

"Lichess" é marca do Lichess; o showdrez-play não é afiliado ao Lichess nem endossado por ele.

**A marca Showdrez não está sob a AGPL.** O nome "Showdrez" e o logo da coroa (os arquivos em
`showdrez/marca/` e as imagens que `showdrez/marca/gerar.mjs` grava em `public/logo/`) são marca de
Daniel Aguiar de Sousa. A AGPL vale para o código; ela não dá licença de uso da marca. Quem quiser usar este
código para outro site deve trocar o nome e o logo pelos seus.

## Origem

- Base: `lichess-org/lila`, commit `53afa0384d624781fe8afa2440eac69437ff9d15` (30/12/2026),
  o mesmo da imagem oficial `ghcr.io/lichess-org/lila-server` usada antes da imagem própria.
- Nossas mudanças: todos os commits cujo título começa com `showdrez:`.
  `git log --oneline 53afa03..HEAD` lista todas.

## O que mudou em relação ao lila

1. **Torneios automáticos desligáveis** — `tournament.scheduler.enabled` e
   `swiss.official.enabled` (padrão: ligados, como no Lichess). O showdrez-play desliga os dois:
   só existem torneios criados por pessoas.
2. **Temas com as cores do Showdrez** — tema escuro roxo (padrão para contas novas e visitantes)
   e tema claro, mudando só as variáveis de cor em `ui/lib/css/theme/`. Tabuleiro padrão: o
   "purple", que já existe no lila.
3. **Link de código-fonte** — aponta para este repositório (exigência da AGPL para versões
   modificadas oferecidas pela rede).
4. **Marca do Showdrez na página inicial e no menu** — sem os textos e links próprios do Lichess
   (sobre, doação, loja, app, redes sociais, "Lichess TV", "lichess.org" no menu e no login,
   pedido de doação nas boas-vindas). O crédito ao Lichess fica visível na página inicial
   ("Baseado no Lichess") junto com o link do código-fonte. As páginas que
   descrevem o próprio Lichess (`/faq`, `/lag`, `/patron`, `/features`, `/app`, `/developers`...)
   redirecionam para `/about`.
5. **Logo do Showdrez no lugar do cavalo do Lichess** — favicon, ícones de "instalar como app",
   selo de notificação, logo da tela de login, imagem de compartilhamento (og:image), ícone do
   cabeçalho e a marca-d'água da página inicial. As imagens são geradas por
   `showdrez/marca/gerar.mjs` por cima dos arquivos de `public/logo/` **mantendo os nomes
   `lichess-*`**, para não mexer em cada referência do código. O manifesto do app também troca
   nome, descrição e cores, e deixa de indicar os apps do Lichess para celular.
6. **`showdrez/`** — Dockerfiles das duas imagens (servidor e assets, no mesmo formato das
   oficiais), script de build, script dos usuários de sistema do MongoDB e exemplos de
   configuração/compose (sem segredos).
7. **Textos em português** — página 404 e a frase "não aceita novas mensagens"; e nenhuma
   mensagem automática de boas-vindas para contas novas.
8. **Páginas do site** (`showdrez/paginas/`) — Termos de Uso, Política de Privacidade, Sobre,
   Fair play e Dicas de evento, em Markdown, gravadas no CMS do lila (coleção `cms_page`) por
   `showdrez/paginas/paginas.sh`, sem mudar código. Inglês e espanhol ficam em
   `en/` e `es/`; Termos e Privacidade só existem em português, com aviso nos outros idiomas.

9. **Coroa nas demais imagens** — troféus, `favicon.ico`, ícone do iPhone, imagens padrão e o glifo
   `logo` da fonte de ícones: `showdrez/marca/gerar-imagens.mjs`, `gerar.mjs` e `fonte.py`.
10. **Mensagens automáticas em português** — chat de torneio suíço e de partida, avisos de moderação,
   e-mails e notificações. As antigas já gravadas: `showdrez/mongo/chat-em-portugues.js`.
11. **Siglas brasileiras de títulos só na tela, e só em português** (nos outros idiomas, IM, FM, NM…; `TituloBr.scala` e `userLink.ts`): banco, API, PGN e
   CSV continuam com as siglas internacionais.
12. **Traduções** — `showdrez/traducoes-showdrez.py` troca o nome em todos os idiomas. Ao juntar uma
   versão nova do lila, em conflito dentro de `translation/` fique com a deles e rode o script de novo.
13. **Imagens de link (og:image)** — artes do Daniel, 1200×630, JPEG abaixo de 300 KB (o WhatsApp falha com
   imagem pesada). Padrão do site: `public/logo/og-padrao.jpg`. Torneios (arena e suíço), pelo ritmo:
   `og-torneio-{ultrabullet,bullet,blitz,rapida,classico}.jpg` (clássico e correspondência usam `classico`);
   torneios de escudo: `og-escudo-{bullet,blitz,rapida}.jpg`;
   listas `/tournament` e `/swiss`: `og-torneio-arena.jpg` e `og-torneio-suico.jpg`. Link de desafio (antes de a
   partida começar): `og-duelo.jpg`. Para trocar uma arte,
   substitua o arquivo com o mesmo nome. `showdrez/marca/torneios.mjs` é o gerador antigo, sem uso.
14. **Google Analytics 4 com opção de saída** — link "Não quero ser medido"; nunca no modo infantil (`ui/site/src/medicao.ts`).
   Ligado só se `showdrez.analytics.ga4` tiver um ID no `lila.conf`; o padrão é desligado.
15. **Botão "Instalar app"** — no cabeçalho e num cartão da página inicial, só para quem não instalou e nunca durante
   uma partida (`ui/site/src/instalarApp.ts`, janelas de ajuda em `ui/bits/src/bits.instalarApp.ts`). O "Ver vídeo" da
   ajuda só aparece se existir `public/videos/tutorial-instalar-android.mp4`.
16. **Torneios de escudo mensais** (`EscudoScheduler.scala`) — Bullet, Blitz e Rápida, com `tournament.scheduler.enabled`
   desligado. Liga com `showdrez.escudos.enabled = true`; dias, horas, ritmos e exceções ficam na coleção `showdrez_escudo`,
   lida a cada minuto (sem reinício). Ver e remarcar: `showdrez/mongo/escudos.sh`. Diferente do Lichess, não exigem um
   mínimo de partidas valendo rating.
17. **Selo de treinador** (`SeloTreinador.scala`, campo `user4.selo`) — FST, FT, FI, NI, DI e PROF, só exibição, separado do
   título. Pedido em `/account/coach`, no mesmo fluxo, fila (`/verify-title/queue`) e coleção (`title_request`) da verificação
   de título; fotos apagadas na decisão. Ao voltar para uma versão anterior a esta, tire antes da coleção os pedidos com
   `data.selo` (a versão antiga não sabe lê-los).
   Na tela é um selinho desenhado depois do nome (`public/images/showdrez/selo-treinador.svg`, `.uselo`), sem letras; a dica
   sai ao passar o mouse ou tocar (`ui/site/src/dicaSelo.ts`). Fora da lista de flairs: capelo, professores, estudantes,
   escola e letras que imitem títulos (`ignoredEmoji` em `bin/flair/generate.ts`); quem usar um deles perde o flair.
18. **Página `/coach` desligada** (404) até `showdrez.coach.enabled = true`. Ligada, cada selo aprovado passa a dar acesso ao
   perfil de treinador; para quem já tinha selo:
   `db.user4.updateMany({selo:{$exists:true}},{$addToSet:{roles:"ROLE_COACH"}})`.
19. **Pódio no celular** — aparece também em telas estreitas, até 650 px (`_podium.scss`).
20. **Nada sai sozinho para o Lichess** — vazios por padrão no `base.conf`: `api.influx_event.endpoint`, `game.gifUrl`
    (sem gerador, sem GIF), espelho da FIDE e push do app. Fora também: livro de aberturas dos robôs,
    página de pesquisa, liberação de `http.lichess.org` nos torneios e imagens do Lichess em textos. `SemLichessTest` vigia o `base.conf`.
21. **Gerador de GIF próprio** (`showdrez/gif/`) — o lila-gif com uma mudança nossa: temas carregados só quando pedidos (de 317 MB
    para 1 MB parado) e siglas brasileiras em dourado. `lila_gif` desenha, `lila_gif_guarda` (nginx) guarda os prontos por
    7 dias, até 300 MB. Os dois ficam numa rede interna, sem porta nem saída para a internet. Limites: 10 GIFs por minuto por IP
    e 30 no site todo (`Limiters.scala`). Tema que o gerador não conhece vira roxo e cburnett (`GifProprio.scala`).
22. **Compartilhar partida** — o link da partida mostra um cartão 1200×630 (JPEG, ~160 KB) desenhado pelo nosso gerador
    (`showdrez/gif/cartao.rs`), em `/cartao/partida/<id>.jpg`, fora de `/game/`, que o `robots.txt` fecha. Título, descrição e
    dados do cartão: `CartaoPartida.scala`. O endereço leva `?v=<lance>` (com `f` no fim), porque as redes guardam a imagem pelo
    endereço; `?l=en|es` muda o idioma. Gerador parado: o link usa `og-padrao.jpg`. Botão "Compartilhar" no fim da partida, no
    menu dela e na análise (`ui/lib/src/game/compartilhar.ts`): Web Share no celular, WhatsApp e "Copiar link" no computador.
    As frases existem nos dois lados, com testes iguais: mudou uma, mude a outra. Letra do cartão: Montserrat (licença OFL).
    Tabuleiro e peças: o botão põe no link o tema de quem compartilha (`?b=brown&p=cburnett`); sem isso, vale o tema salvo do
    vencedor (sem vencedor, das brancas; se só um tem conta, dele) e, sem conta, o padrão (`app/mashup/TemaDoCartao.scala`). O
    gerador traz os 26 tabuleiros 2D e os 43 conjuntos de peças do site em `showdrez/gif/temas/`; mudou `Theme.scala` ou
    `PieceSet.scala`, rode `showdrez/gif/temas.mjs`. Nome desconhecido vira o padrão. Os ajustes de brilho e cor não entram.
    Partida sem relógio nem prazo por lance aparece como "Sem relógio".
23. **Robôs de prévia** — no `robots.txt`, só os robôs de prévia das redes sociais (WhatsApp, Facebook, X, Telegram, Discord,
    Slack e LinkedIn) leem `/game/`; o Google e os demais continuam fora (`StaticContent.scala`).
24. **Apoiar o Showdrez** — no menu, no rodapé da página inicial e num cartão que a pessoa pode fechar
    (`ui/lobby/src/view/apoio.ts`). Abre `https://showdrez.com.br/apoie` em outra aba: nenhum pagamento acontece aqui.
    Não aparece no modo infantil.
25. **Código-fonte em todas as páginas** — um rodapé curto com o link deste repositório e o crédito ao Lichess
    (`lobby.scala`), como pede a AGPL. Some no modo zen; a página inicial tem o seu próprio.
26. **TV sem partida** — `/tv`, os canais e `/games` mostram "Nenhuma partida ao vivo agora" com o botão de jogar, no lugar
    do 404 (`TvUi.scala`).
27. **Transmissões** — no menu Assistir. Só cria transmissão quem tem a permissão `CRIAR_TRANSMISSAO`, dada em
    `/broadcast/authorized` por quem tem `STUDY_ADMIN`; ela vale sem a verificação em duas etapas, ao contrário das permissões
    de moderação. `RELAY` e `STUDY_ADMIN` já a incluem. Página de ajuda: `showdrez/paginas/broadcasts.md`. O formulário tem
    os três idiomas, e o destaque na página inicial usa português por padrão, que aparece para todos.
28. **Ranking da equipe** — módulo nosso, `modules/equipeRanking`, desligado até o líder ligar nas configurações da equipe.
    Classificação do mês, do ano e geral; escudo do campeão do mês ao lado do nome; temporadas com ou sem etapas, com taça no
    fim. Só lê as coleções do lila, todas em `Fontes.scala` (é lá que se ajusta se o Lichess mudar o formato), e grava nas suas,
    `equipe_ranking*`. Ao fim de cada torneio guarda uma cópia do resultado de quem era membro naquela hora. O torneio conta no
    mês em que termina, no horário de Brasília; confronto entre equipes não conta. Uma rotina a cada minuto vira o mês e
    encerra as temporadas vencidas. Equipe que esconde os membros: só eles veem, sem selo nem troféu; turma escolar não liga.
    Escudo e taça só valem com 5 jogadores diferentes no período (`Regras.minimoDeJogadores`), sem contar contas marcadas.
    Se o campeão é marcado depois, o prêmio já entregue passa ao seguinte sem exigir o mínimo de novo.
    Telas: `EquipeRankingUi.scala`, `ui/team/css/_ranking.scss`. Campo "Vale para": `ui/bits/src/valePara.ts`.

Continuam citando o Lichess de propósito: o link do código-fonte, "Baseado no Lichess", as páginas
Sobre e Termos, e a origem da base pública de problemas.

Nada mais foi alterado. O lila-ws, o MongoDB e o Redis são as imagens oficiais, sem mudança.

## Como construir

```bash
showdrez/build.sh servidor   # imagem showdrez-play-server (pesado: sbt com até 8 GB)
showdrez/build.sh assets     # imagem showdrez-play-assets
```

Configuração de exemplo: `showdrez/exemplo/`. Os segredos de produção NÃO estão neste
repositório: cada instalação gera os seus (veja `showdrez/exemplo/gerar-conf.sh`).

## Uso de IA

As mudanças deste repositório foram feitas com ajuda do **Claude Code** (Anthropic), revisadas e
testadas pelo mantenedor do Showdrez. Este repositório **não** é uma contribuição ao Lichess; para
contribuir com o Lichess, siga o [`AI_POLICY.md`](../AI_POLICY.md) e o
[`CONTRIBUTING.md`](../CONTRIBUTING.md) deles.
