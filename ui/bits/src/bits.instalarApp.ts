import { frag } from 'lib';
import { licon } from 'lib/licon';
// showdrez-play: janelas de ajuda do botão "Instalar app" (ui/site/src/instalarApp.ts)
import { tres } from 'lib/tres';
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
    <h2>${tres('Instalar no iPhone ou iPad', 'Install on iPhone or iPad', 'Instalar en iPhone o iPad')}</h2>
    <ol class="instalar-ajuda__passos">
      ${passo(1, desenhos.compartilhar, tres('Toque no botão Compartilhar', 'Tap the Share button', 'Toca el botón Compartir'), tres('O quadrado com a seta para cima, na barra do Safari. Se ele não aparecer, toque antes em •••', 'The square with an arrow pointing up, in the Safari bar. If you don’t see it, tap ••• first', 'El cuadrado con la flecha hacia arriba, en la barra de Safari. Si no aparece, toca antes •••'))}
      ${passo(2, desenhos.adicionarTela, tres('Escolha “Adicionar à Tela de Início”', 'Choose “Add to Home Screen”', 'Elige “Agregar a Inicio”'), tres('Role a lista para baixo até encontrar.', 'Scroll down the list to find it.', 'Baja por la lista hasta encontrarlo.'))}
      ${passo(3, desenhos.confirmar, tres('Toque em “Adicionar”', 'Tap “Add”', 'Toca “Agregar”'), tres('O Showdrez aparece na tela do aparelho, como um app.', 'Showdrez appears on your home screen, like an app.', 'Showdrez aparece en la pantalla del dispositivo, como una app.'))}
    </ol>`,
  outro: `
    <h2>${tres('Instalar no iPhone ou iPad', 'Install on iPhone or iPad', 'Instalar en iPhone o iPad')}</h2>
    <p>${tres('Para instalar, abra <strong>showdrez.com</strong> no <strong>Safari</strong>.', 'To install, open <strong>showdrez.com</strong> in <strong>Safari</strong>.', 'Para instalar, abre <strong>showdrez.com</strong> en <strong>Safari</strong>.')}</p>
    <div class="copy-me">
      <input class="copy-me__target instalar-ajuda__link" readonly value="${endereco}" aria-label="${tres('Endereço do site', 'Site address', 'Dirección del sitio')}">
      <button type="button" class="copy-me__button button button-metal instalar-ajuda__copiar">${tres('Copiar link', 'Copy link', 'Copiar enlace')}</button>
    </div>
    <p class="instalar-ajuda__nota">${tres('Depois, no Safari, toque outra vez em “Instalar”.', 'Then, in Safari, tap “Install” again.', 'Después, en Safari, toca otra vez “Instalar”.')}</p>`,
  ajuda: `
    <h2>${tres('Instalar o app do Showdrez', 'Install the Showdrez app', 'Instalar la app de Showdrez')}</h2>
    <p>${tres('Toque nos 3 pontinhos <strong>⋮</strong> e escolha <strong>“Instalar app”</strong> ou <strong>“Adicionar à tela inicial”</strong>.', 'Tap the 3 dots <strong>⋮</strong> and choose <strong>“Install app”</strong> or <strong>“Add to Home screen”</strong>.', 'Toca los 3 puntos <strong>⋮</strong> y elige <strong>“Instalar app”</strong> o <strong>“Agregar a la pantalla principal”</strong>.')}</p>
    <div class="instalar-ajuda__video"></div>
    <p class="instalar-ajuda__nota">${tres('Em alguns aparelhos a opção se chama “Instalar e criar atalho”. Não achou? Abra showdrez.com no Chrome.', 'On some devices the option is called “Install and create shortcut”. Can’t find it? Open showdrez.com in Chrome.', 'En algunos dispositivos la opción se llama “Instalar y crear acceso directo”. ¿No la encuentras? Abre showdrez.com en Chrome.')}</p>`,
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
  botao.textContent = copiou
    ? tres('Link copiado', 'Link copied', 'Enlace copiado')
    : tres('Copie o endereço ao lado', 'Copy the address shown', 'Copia la dirección de al lado');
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
    `<button type="button" class="button button-metal text" data-icon="${licon.PlayTriangle}">${tres('Ver vídeo', 'Watch video (in Portuguese)', 'Ver video (en portugués)')}</button>`,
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
