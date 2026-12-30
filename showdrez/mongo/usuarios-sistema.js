// showdrez-play: usuários de sistema que o lila espera encontrar no banco.
// Sem eles, por exemplo, a moderação automática falha com "User ai is missing"
// (ReportApi.automodReporter) e as rotinas que agem "como lichess" falham.
//
// IDEMPOTENTE: só cria quem não existe ($setOnInsert); nunca altera conta existente.
// SEM SENHA (sem bpass): ninguém consegue entrar com estas contas.
//
// Uso (no servidor):
//   docker compose exec -T mongodb mongosh --quiet lichess < showdrez/mongo/usuarios-sistema.js
//
// Lista baseada em modules/core/src/main/userId.scala (UserId.*) e nos usuários
// especiais do lila-db-seed. "ghost" NÃO é criado: no lila ele marca contas apagadas.

const agora = new Date()
const sistema = [
  { id: 'lichess', nome: 'lichess', roles: ['ROLE_VERIFIED'] },
  { id: 'ai', nome: 'AI', roles: [] },
  { id: 'broadcaster', nome: 'Broadcaster', roles: ['ROLE_STUDY_ADMIN'] },
  { id: 'openingexplorer', nome: 'OpeningExplorer', roles: [] },
  { id: 'irwin', nome: 'Irwin', roles: [] },
  { id: 'kaladin', nome: 'Kaladin', roles: [] },
  { id: 'watcherbot', nome: 'WatcherBot', roles: [] },
]

let criados = 0
for (const u of sistema) {
  const r = db.user4.updateOne(
    { _id: u.id },
    {
      $setOnInsert: {
        username: u.nome,
        email: `${u.id}@localhost`,
        enabled: true,
        createdAt: agora,
        seenAt: agora,
        lang: 'pt-BR',
        roles: u.roles,
        marks: [],
        kid: false,
        count: { game: 0, ai: 0, rated: 0, win: 0, winH: 0, loss: 0, lossH: 0, draw: 0, drawH: 0 },
        time: { total: 0, tv: 0 },
        len: u.id.length,
      },
    },
    { upsert: true },
  )
  if (r.upsertedCount) criados++
}
const presentes = db.user4.countDocuments({ _id: { $in: sistema.map(u => u.id) } })
const comSenha = db.user4.countDocuments({ _id: { $in: sistema.map(u => u.id) }, bpass: { $exists: true } })
print(`usuários de sistema: ${criados} criados agora, ${presentes}/${sistema.length} presentes, ${comSenha} com senha (pré-existentes)`)
