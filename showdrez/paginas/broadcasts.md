---
chave: broadcasts
titulo: Sobre as transmissões
---
Uma transmissão mostra, ao vivo, as partidas de um torneio jogado em outro lugar: num salão, com tabuleiros eletrônicos ou com alguém anotando os lances.

## Como assistir

- Abra **Assistir > [Transmissões](/broadcast)** e escolha o torneio. Não precisa de conta.
- Em **Tabuleiros** aparecem todas as mesas da rodada. Toque numa mesa para ver a partida lance a lance, com análise do computador.
- Os lances chegam sozinhos, sem atualizar a página. Algumas organizações pedem um atraso de alguns minutos.
- Com uma conta, ligue **Seguir publicações** para saber quando a próxima rodada começar.

A página de transmissões mostra as **oficiais**, escolhidas pela equipe do Showdrez. As transmissões **da comunidade** abrem pelo link que a organização divulga.

## Quer transmitir o seu torneio?

Só contas autorizadas criam transmissões. Para pedir a autorização, escreva para **showdrez@gmail.com** com:

1. o nome da sua conta no Showdrez Play;
2. o nome do torneio, a cidade e as datas;
3. de onde virão os lances (veja as fontes abaixo).

Com a conta autorizada, abra **Transmissões > Minhas transmissões > Nova transmissão ao vivo**. Primeiro você cadastra o torneio; depois, cada rodada.

## De onde podem vir os lances

Em cada rodada, escolha o tipo de fonte.

### LiveChess Cloud (tabuleiros DGT)

Escolha **Um link de PGN ou do LiveChess Cloud (DGT)** e cole o endereço da transmissão com o número da rodada no fim, assim: `https://view.livechesscloud.com/#código-do-torneio/1`.

### Link de PGN

Serve o endereço público de qualquer arquivo PGN que seja atualizado durante a rodada. O Showdrez consulta o link a cada poucos segundos. O endereço precisa abrir sem senha e sem redirecionar para outro.

### Showdrez Live

O [Showdrez Live](https://live.showdrez.com) é o nosso aplicativo de planilha eletrônica. No painel do árbitro do Live, abra o torneio, entre em **Transmissão > Link de PGN por rodada** e toque em **Copiar**. Aqui, escolha **Um link de PGN ou do LiveChess Cloud (DGT)** e cole. O endereço é assim: `https://live.showdrez.com/api/live/v1/nome-do-torneio/rodada/1.pgn`.

Deixe o campo **Atraso em segundos** vazio: o atraso configurado no Live já vem aplicado, e os dois se somariam.

### Envio pela API

Para programas que mandam os lances direto para cá. Escolha **Envio pela API ou upload de PGN** e salve a rodada: a tela mostra o endereço de envio. O programa precisa de uma [chave de acesso](/account/oauth/token) com a permissão `study:write`. A cada lance, ele envia o PGN das partidas com todos os lances até ali:

```
POST https://showdrez.com/api/broadcast/round/CÓDIGO-DA-RODADA/push
Authorization: Bearer SUA-CHAVE
Content-Type: text/plain
```

A chave vale como uma senha: não publique nem mande para ninguém.

### Upload de PGN

Escolha **Envio pela API ou upload de PGN**, salve, abra a página da rodada, toque na aba **1 Jogo** (fica abaixo do chat) e em **Adicionar um novo capítulo**, aba **PGN**. Bom para publicar as partidas depois da rodada.

## Dicas

- Faça um teste antes, com uma transmissão **privada** e um PGN antigo.
- Cada rodada mostra até 100 partidas.
- Confira se você tem autorização da organização do torneio para transmitir.

Dúvidas? Veja a página de [Contato](/contact).
