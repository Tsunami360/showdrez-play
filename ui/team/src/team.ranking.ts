import { text } from 'lib/xhr';

// showdrez-play: placar do mês da equipe; busca de novo a cada 30 segundos, só com a página à vista
site.load.then(() => {
  const placar = document.querySelector<HTMLElement>('.eqr-placar');
  const url = placar?.dataset.url;
  if (!placar || !url) return;
  let ultimo: string | undefined;
  setInterval(async () => {
    if (document.hidden) return;
    try {
      const html = await text(url);
      if (html !== ultimo) placar.innerHTML = html;
      ultimo = html;
    } catch {
      // sem rede ou ranking desligado: fica o que já está na tela
    }
  }, 30_000);
});
