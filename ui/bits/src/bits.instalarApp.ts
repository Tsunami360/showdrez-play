// showdrez-play: janelas de ajuda do botão "Instalar app" (ui/site/src/instalarApp.ts)
import { frag } from 'lib';
import { licon } from 'lib/licon';
import { domDialog } from 'lib/view';

type Modo = 'safari' | 'outro' | 'ajuda';

const endereco = 'https://showdrez.com';
const video = 'videos/tutorial-instalar-android.mp4';

const svg = (miolo: string) =>
  `<svg viewBox="0 0 48 48" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${miolo}</svg>`;

const desenhos = {
  compartilhar: svg(
    '<path d="M17 19h-3a3 3 0 0 0-3 3v17a3 3 0 0 0 3 3h20a3 3 0 0 0 3-3V22a3 3 0 0 0-3-3h-3"/><path d="M24 29V6"/><path d="m16 13 8-8 8 8"/>',
  ),
  adicionarTela: svg('<rect x="8" y="8" width="32" height="32" rx="8"/><path d="M24 16v16M16 24h16"/>'),
  confirmar: svg('<circle cx="24" cy="24" r="17"/><path d="m16 25 6 6 11-13"/>'),
};

const passo = (n: number, desenho: string, texto: string, nota = '') =>
  `<li><span class="instalar-ajuda__desenho">${desenho}</span><div><strong>${n}. ${texto}</strong>${nota && `<small>${nota}</small>`}</div></li>`;

const conteudo: Record<Modo, string> = {
  safari: `
    <h2>Instalar no iPhone ou iPad</h2>
    <ol class="instalar-ajuda__passos">
      ${passo(1, desenhos.compartilhar, 'Toque no botão Compartilhar', 'O quadrado com a seta para cima, na barra do Safari. Se ele não aparecer, toque antes em •••')}
      ${passo(2, desenhos.adicionarTela, 'Escolha “Adicionar à Tela de Início”', 'Role a lista para baixo até encontrar.')}
      ${passo(3, desenhos.confirmar, 'Toque em “Adicionar”', 'O Showdrez aparece na tela do aparelho, como um app.')}
    </ol>`,
  outro: `
    <h2>Instalar no iPhone ou iPad</h2>
    <p>Para instalar, abra <strong>showdrez.com</strong> no <strong>Safari</strong>.</p>
    <div class="copy-me">
      <input class="copy-me__target instalar-ajuda__link" readonly value="${endereco}" aria-label="Endereço do site">
      <button type="button" class="copy-me__button button button-metal instalar-ajuda__copiar">Copiar link</button>
    </div>
    <p class="instalar-ajuda__nota">Depois, no Safari, toque outra vez em “Instalar”.</p>`,
  ajuda: `
    <h2>Instalar o app do Showdrez</h2>
    <p>Toque nos 3 pontinhos <strong>⋮</strong> e escolha <strong>“Instalar app”</strong> ou <strong>“Adicionar à tela inicial”</strong>.</p>
    <div class="instalar-ajuda__video"></div>
    <p class="instalar-ajuda__nota">Em alguns aparelhos a opção se chama “Instalar e criar atalho”. Não achou? Abra showdrez.com no Chrome.</p>`,
};

export async function initModule({ modo }: { modo: Modo }): Promise<void> {
  const dlg = await domDialog({
    class: 'instalar-ajuda',
    css: [{ key: 'bits.instalarApp' }],
    htmlText: conteudo[modo],
    closeButton: true,
    modal: true,
    easyClose: 'clickOutside',
    actions: { selector: '.instalar-ajuda__copiar', listener: (_, d) => copiar(d.view) },
  });
  if (modo === 'ajuda') oferecerVideo(dlg.view.querySelector('.instalar-ajuda__video')!);
  dlg.show();
}

async function copiar(view: HTMLElement) {
  const campo = view.querySelector<HTMLInputElement>('.instalar-ajuda__link')!;
  const botao = view.querySelector<HTMLElement>('.instalar-ajuda__copiar')!;
  let copiou = true;
  try {
    await navigator.clipboard.writeText(endereco);
  } catch {
    // telas internas de outros apps podem negar a área de transferência
    campo.select();
    copiou = document.execCommand('copy');
  }
  botao.textContent = copiou ? 'Link copiado' : 'Copie o endereço ao lado';
}

// O vídeo só é baixado no toque. Antes disso só se pergunta (HEAD) se o arquivo existe no servidor.
async function oferecerVideo(lugar: HTMLElement) {
  const src = site.asset.url(video);
  const existe = await fetch(src, { method: 'HEAD' }).then(
    r => r.ok,
    () => false,
  );
  if (!existe) return;
  const botao = frag<HTMLButtonElement>(
    `<button type="button" class="button button-metal text" data-icon="${licon.PlayTriangle}">Ver vídeo</button>`,
  );
  botao.addEventListener('click', () => {
    const v = document.createElement('video');
    v.controls = true;
    v.playsInline = true;
    v.src = src;
    lugar.replaceChildren(v);
    v.play().catch(() => {}); // se o navegador não deixar, ficam os controles
  });
  lugar.append(botao);
}
