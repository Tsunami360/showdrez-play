#!/usr/bin/env bash
# showdrez-play: grava as páginas de showdrez/paginas/*.md no CMS do lila (coleção cms_page).
#
# Uso (na pasta do compose, ou com COMPOSE_DIR apontando para ela):
#   showdrez/paginas/paginas.sh conferir   # só lê: mostra o que existe e o que mudaria (padrão)
#   showdrez/paginas/paginas.sh aplicar    # cria ou atualiza as páginas (pode rodar de novo à vontade)
#   showdrez/paginas/paginas.sh voltar     # apaga SÓ as páginas que este script cadastra
#
# Cada arquivo .md começa com um cabeçalho:
#   ---
#   chave: tos
#   titulo: Termos de Uso
#   ---
# Cada página é gravada duas vezes, em "pt" e uma cópia em "en" (reserva para
# navegador em outro idioma), com _id fixo "showdrez-<chave>-<idioma>". É esse _id
# que torna o script idempotente e que limita o "voltar" ao que ele mesmo criou.
# Se já existir uma página com a mesma chave e idioma criada por outro caminho
# (painel /cms), o script para sem gravar nada.
set -euo pipefail

ACAO=${1:-conferir}
case "$ACAO" in aplicar|voltar|conferir) ;; *) echo "uso: $0 [conferir|aplicar|voltar]" >&2; exit 2 ;; esac

AQUI=$(cd "$(dirname "$0")" && pwd)
COMPOSE_DIR=${COMPOSE_DIR:-.}

JS=$(python3 - "$AQUI" "$ACAO" <<'PY'
import json, pathlib, sys
pasta, acao = pathlib.Path(sys.argv[1]), sys.argv[2]
paginas = []
for f in sorted(pasta.glob("*.md")):
    linhas = f.read_text(encoding="utf-8").split("\n")
    if linhas[0].strip() != "---":
        sys.exit(f"{f.name}: falta o cabeçalho ---")
    fim = linhas.index("---", 1)
    cab = dict(l.split(":", 1) for l in linhas[1:fim] if ":" in l)
    cab = {k.strip(): v.strip() for k, v in cab.items()}
    if not cab.get("chave") or not cab.get("titulo"):
        sys.exit(f"{f.name}: cabeçalho sem chave ou titulo")
    paginas.append({"chave": cab["chave"], "titulo": cab["titulo"],
                    "markdown": "\n".join(linhas[fim + 1:]).strip() + "\n"})
print(f"const ACAO = {json.dumps(acao)};")
print(f"const PAGINAS = {json.dumps(paginas, ensure_ascii=False)};")
print(r"""
const IDIOMAS = ['pt', 'en'];
const coll = db.cms_page;
const alvos = [];
PAGINAS.forEach(p => IDIOMAS.forEach(lang => alvos.push({ id: `showdrez-${p.chave}-${lang}`, lang, p })));

if (ACAO === 'voltar') {
  const r = coll.deleteMany({ _id: { $in: alvos.map(a => a.id) } });
  print(`apagadas: ${r.deletedCount} (de ${alvos.length} possíveis)`);
  quit(0);
}

let conflitos = 0;
alvos.forEach(({ id, lang, p }) => {
  const outro = coll.findOne({ key: p.chave, language: lang, _id: { $ne: id } }, { _id: 1 });
  if (outro) { conflitos++; print(`CONFLITO: já existe ${p.chave}/${lang} com _id ${outro._id} (criada por outro caminho)`); }
});
if (conflitos) { print('nada foi gravado.'); quit(1); }

alvos.forEach(({ id, lang, p }) => {
  const atual = coll.findOne({ _id: id });
  const igual = atual && atual.key === p.chave && atual.title === p.titulo &&
    atual.markdown === p.markdown && atual.language === lang && atual.live === true;
  const estado = !atual ? 'nova' : igual ? 'igual' : 'muda';
  if (ACAO === 'aplicar' && estado !== 'igual') {
    coll.updateOne(
      { _id: id },
      { $set: { key: p.chave, title: p.titulo, markdown: p.markdown, language: lang,
                live: true, by: 'lichess', at: new Date() },
        $unset: { canonicalPath: '' } },
      { upsert: true }
    );
  }
  const verbo = ACAO === 'aplicar' ? { nova: 'criada', muda: 'atualizada', igual: 'sem mudança' }[estado]
                                   : { nova: 'não existe (seria criada)', muda: 'diferente do arquivo (seria atualizada)', igual: 'igual ao arquivo' }[estado];
  print(`${id}: ${verbo}`);
});
print(`total na cms_page: ${coll.countDocuments()}`);
""")
PY
)

cd "$COMPOSE_DIR"
docker compose exec -T mongodb mongosh --quiet lichess --eval "$JS"
