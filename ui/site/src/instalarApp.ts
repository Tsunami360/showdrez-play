// showdrez-play: convite para instalar o site como aplicativo (PWA). Aparece no cabeçalho e num cartão da
// página inicial (ui/lobby), só para quem ainda não instalou. Durante uma partida o servidor nem põe o botão.
import { isIos } from 'lib/device';
import { storage } from 'lib/storage';

interface ConviteNativo extends Event {
  prompt(): Promise<void>;
  userChoice: Promise<{ outcome: 'accepted' | 'dismissed' }>;
}

const instalado = storage.boolean('showdrez.app.instalado');
const cartaoFechado = storage.boolean('showdrez.app.cartao.fechado');
const emApp = window.matchMedia('(display-mode: standalone)');

let convite: ConviteNativo | undefined;

const dentroDoApp = () => emApp.matches || (navigator as { standalone?: boolean }).standalone === true;

function mostrar() {
  const pode = !dentroDoApp() && !instalado.get();
  document.body.classList.toggle('pode-instalar-app', pode);
  document.body.classList.toggle('pode-ver-cartao-app', pode && !cartaoFechado.get());
}

// Fora do boot() porque o Chrome pode avisar antes dele. Se ele oferece a instalação, o app não está
// instalado (ou foi desinstalado), mesmo que aqui esteja anotado que sim.
window.addEventListener('beforeinstallprompt', e => {
  e.preventDefault();
  convite = e as ConviteNativo;
  instalado.set(false);
  mostrar();
});
window.addEventListener('appinstalled', () => {
  convite = undefined;
  instalado.set(true);
  mostrar();
});

// No iPhone só o Safari instala. Os outros navegadores e as telas internas de WhatsApp, Instagram etc.
// se denunciam pelo nome ou por não trazerem "Version/… Safari/…".
const ehSafari = (ua: string) =>
  /Version\/[\d.]+.* Safari\//.test(ua) &&
  !/CriOS|FxiOS|EdgiOS|OPiOS|OPT\/|OPX\/|GSA\/|DuckDuckGo|Brave|YaBrowser|Instagram|FBA[NV]|WhatsApp|Line\//.test(
    ua,
  );

async function instalar() {
  if (!convite) {
    const modo = !isIos() ? 'ajuda' : ehSafari(navigator.userAgent) ? 'safari' : 'outro';
    await site.asset.loadEsm('bits.instalarApp', { init: { modo } });
    return;
  }
  const c = convite;
  convite = undefined; // cada aviso do navegador abre a janela uma vez só
  await c.prompt();
  if ((await c.userChoice).outcome === 'accepted') {
    instalado.set(true);
    mostrar();
  }
}

export default function instalarApp(): void {
  // quem usa o app no Chrome/Edge não precisa do convite ao abrir o site no navegador
  if (dentroDoApp() && 'onbeforeinstallprompt' in window) instalado.set(true);
  mostrar();
  emApp.addEventListener?.('change', mostrar);
  document.addEventListener('click', e => {
    const alvo = e.target as HTMLElement;
    if (alvo.closest?.('.instalar-app__fechar')) {
      cartaoFechado.set(true);
      mostrar();
    } else if (alvo.closest?.('.instalar-app__abrir')) instalar();
  });
}
