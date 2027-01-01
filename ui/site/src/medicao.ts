import { storage } from 'lib/storage';
// showdrez-play: Google Analytics 4 (medição de audiência, por legítimo interesse) com opção de saída.
// Mede por padrão, menos quem clicou em "Não quero ser medido" e as contas em modo infantil, em que o
// servidor nem põe o ID na página. Anúncios e Google Signals, nunca.
// O ID vem do lila.conf (showdrez.analytics.ga4); sem ele, nada disto existe na página.
import { tres } from 'lib/tres';

// 'nao' = não quer ser medido. É a mesma chave do antigo aviso de cookies: quem recusou lá continua fora.
const escolha = storage.make('showdrez.cookies');
const saiu = () => escolha.get() === 'nao';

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
  gtag('consent', 'default', { analytics_storage: 'granted', ...anuncios });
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
  barrarFila();
  const s = document.createElement('script');
  s.async = true;
  s.src = `https://www.googletagmanager.com/gtag/js?id=${id}`;
  document.head.append(s);
}

/** O gtag.js junta eventos e envia segundos depois: quem acabou de sair não pode ter essa fila enviada. */
function barrarFila() {
  const barra = (alvo: unknown) =>
    saiu() &&
    /^https:\/\/[\w.-]*google-analytics\.com\//.test(alvo instanceof Request ? alvo.url : String(alvo));
  const buscar = window.fetch.bind(window);
  window.fetch = (alvo, opcoes) =>
    barra(alvo) ? Promise.resolve(new Response(null, { status: 204 })) : buscar(alvo, opcoes);
  const avisar = navigator.sendBeacon.bind(navigator);
  navigator.sendBeacon = (alvo, dados) => barra(alvo) || avisar(alvo, dados);
}

function parar(id: string) {
  (window as any)[`ga-disable-${id}`] = true;
  if (carregado) gtag('consent', 'update', { analytics_storage: 'denied', ...anuncios });
  const dominios = ['', `;domain=${location.hostname}`, `;domain=.${location.hostname}`];
  for (const nome of document.cookie.split(';').map(c => c.split('=')[0].trim()))
    if (/^_ga(_|$)/.test(nome)) dominios.forEach(d => (document.cookie = `${nome}=;path=/;max-age=0${d}`));
}

const links = 'a[href$="#nao-medir"]';

function aplicar(id: string) {
  if (saiu()) parar(id);
  else medir(id);
  document
    .querySelectorAll(links)
    .forEach(
      a =>
        (a.textContent = saiu()
          ? tres('Voltar a ser medido', 'Opt back in to analytics', 'Volver a ser medido')
          : tres('Não quero ser medido', 'Opt out of analytics', 'No quiero que me midan')),
    );
}

export default function medicao(): void {
  const id = document.body.dataset.ga4;
  if (!id) return;
  aplicar(id);
  // a escolha feita em outra aba vale nesta também
  window.addEventListener('storage', e => e.key === 'showdrez.cookies' && aplicar(id));
  document.addEventListener('click', e => {
    if (!(e.target as HTMLElement).closest?.(links)) return;
    e.preventDefault();
    if (saiu()) escolha.remove();
    else escolha.set('nao');
    aplicar(id);
  });
}
