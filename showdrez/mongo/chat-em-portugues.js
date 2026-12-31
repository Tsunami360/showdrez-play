// showdrez-play: passa para o português as mensagens automáticas de torneio já gravadas no chat.
// Só mexe em linhas do sistema (autor "lichess") que batem exatamente com os textos antigos. Idempotente.
// Uso: mongosh --quiet lichess chat-em-portugues.js   (fazer backup antes)
const trocas = [
  [/^Round (\d+) started\.$/, 'Rodada $1 iniciada.'],
  [/^Round (\d+) will start soon\.$/, 'A rodada $1 vai começar em breve.'],
  [/^Round (\d+) needs to be scheduled\.$/, 'A rodada $1 precisa ser marcada.'],
  [/^Tournament completed!$/, 'Torneio encerrado!'],
  [/^Tournament cancelled by its creator\.$/, 'Torneio cancelado por quem o criou.'],
  [/^Not enough players left\.$/, 'Não há mais jogadores suficientes.'],
  [/^All possible pairings were played\.$/, 'Todos os emparceiramentos possíveis já foram jogados.'],
];
let linhas = 0, chats = 0;
db.chat.find({ l: /^lichess / }).forEach(c => {
  let mudou = false;
  c.l.forEach((l, i) => {
    if (typeof l !== 'string' || !l.startsWith('lichess ')) return;
    const texto = l.slice(8);
    for (const [de, para] of trocas)
      if (de.test(texto)) {
        db.chat.updateOne({ _id: c._id, [`l.${i}`]: l }, { $set: { [`l.${i}`]: 'lichess ' + texto.replace(de, para) } });
        linhas++; mudou = true;
        break;
      }
  });
  if (mudou) chats++;
});
print(`chat: ${linhas} linha(s) trocada(s) em ${chats} conversa(s)`);
