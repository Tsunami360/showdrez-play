// showdrez-play: aviso de cookies (LGPD) e Google Analytics 4 com o Consent Mode v2 no modo básico.
// Tudo negado por padrão. O gtag.js só é baixado depois de "Aceitar": quem recusa, ou ainda não
// escolheu, não gera requisição nenhuma ao Google. Anúncios e Google Signals, nunca.
// O ID vem do lila.conf (showdrez.analytics.ga4); sem ele, nada disto existe na página.
import { storage } from 'lib/storage';

const escolha = storage.make('showdrez.cookies'); // 'sim' | 'nao'

const anuncios = { ad_storage: 'denied', ad_user_data: 'denied', ad_personalization: 'denied' };

// Páginas nunca medidas: código secreto no endereço, conversa privada e resultado de busca
// (o Google Analytics manda à parte o termo buscado, mesmo com o endereço limpo).
const privadas =
  /^\/(inbox|oauth|auth|account\/oauth|account\/email\/confirm|account\/reopen|password\/reset|signup\/confirm)(\/|$)/;
const buscas = ['q', 's', 'search', 'query', 'keyword', 'text'];

const mensuravel = (u: URL) => !privadas.test(u.pathname) && !buscas.some(b => u.searchParams.has(b));

/** Endereço que pode ir ao Google: sem busca (só utm_*), sem página privada e sem o código secreto de quem joga. */
function enderecoLimpo(endereco: string): string {
  if (!endereco) return '';
  const u = new URL(endereco);
  if (u.origin !== location.origin || !mensuravel(u)) return u.origin + '/';
  const utm = [...u.searchParams].filter(([k]) => k.startsWith('utm_'));
  const busca = utm.length ? `?${new URLSearchParams(utm)}` : '';
  return u.origin + u.pathname.replace(/^\/(game|round-next)\/(\w{8})\w{4}(?=\/|$)/, '/game/$2') + busca;
}

function gtag(..._: unknown[]) {
  // o gtag.js só reconhece o objeto `arguments`, não um array
  ((window as any).dataLayer ??= []).push(arguments);
}

let carregado = false;

function medir(id: string) {
  (window as any)[`ga-disable-${id}`] = false;
  if (!mensuravel(new URL(location.href))) return;
  if (carregado) return gtag('consent', 'update', { analytics_storage: 'granted', ...anuncios });
  carregado = true;
  gtag('consent', 'default', { analytics_storage: 'denied', ...anuncios });
  gtag('consent', 'update', { analytics_storage: 'granted', ...anuncios });
  // "set" antes de "js": a propriedade pode ignorar os parâmetros do "config" e mandaria o endereço completo
  gtag('set', {
    page_location: enderecoLimpo(location.href),
    page_referrer: enderecoLimpo(document.referrer),
    allow_google_signals: false,
    allow_ad_personalization_signals: false,
    ads_data_redaction: true,
  });
  gtag('js', new Date());
  gtag('config', id);
  const s = document.createElement('script');
  s.async = true;
  s.src = `https://www.googletagmanager.com/gtag/js?id=${id}`;
  document.head.append(s);
}

function parar(id: string) {
  (window as any)[`ga-disable-${id}`] = true;
  if (carregado) gtag('consent', 'update', { analytics_storage: 'denied', ...anuncios });
  const dominios = ['', `;domain=${location.hostname}`, `;domain=.${location.hostname}`];
  for (const nome of document.cookie.split(';').map(c => c.split('=')[0].trim()))
    if (/^_ga(_|$)/.test(nome)) dominios.forEach(d => (document.cookie = `${nome}=;path=/;max-age=0${d}`));
}

function mostrarAviso(id: string) {
  document.getElementById('cookies')?.remove();
  const aviso = document.createElement('section');
  aviso.id = 'cookies';
  aviso.setAttribute('aria-label', 'Aviso de cookies');
  aviso.innerHTML =
    '<p>Usamos cookies de análise (Google Analytics) para entender como o site é usado.</p>' +
    '<div><button type="button" class="button" data-cookies="sim">Aceitar</button>' +
    '<button type="button" class="button" data-cookies="nao">Recusar</button>' +
    '<a href="/privacy">Política de Privacidade</a></div>';
  aviso.addEventListener('click', e => {
    const resposta = (e.target as HTMLElement).dataset.cookies;
    if (!resposta) return;
    escolha.set(resposta);
    aviso.remove();
    aplicar(id);
  });
  document.body.append(aviso);
}

const aplicar = (id: string) => (escolha.get() === 'sim' ? medir(id) : parar(id));

export default function cookies(): void {
  const id = document.body.dataset.ga4;
  if (!id) return;
  aplicar(id);
  if (!escolha.get()) mostrarAviso(id);
  // a escolha feita em outra aba vale nesta também
  window.addEventListener('storage', e => {
    if (e.key !== 'showdrez.cookies') return;
    document.getElementById('cookies')?.remove();
    aplicar(id);
  });
  // links "Cookies" (rodapé, menu das páginas e Política de Privacidade): reabrem o aviso
  document.addEventListener('click', e => {
    if (!(e.target as HTMLElement).closest?.('a[href$="#cookies"]')) return;
    e.preventDefault();
    mostrarAviso(id);
    document.querySelector<HTMLElement>('#cookies button')?.focus();
  });
}
