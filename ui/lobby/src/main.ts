import { init, classModule, attributesModule, eventListenersModule, propsModule, type VNode } from 'snabbdom';

import makeCtrl from './ctrl';
import type { LobbyOpts } from './interfaces';
import { makeCarousel } from './view/carousel';
import appView from './view/main';
import tableView from './view/table';

export const patch = init([classModule, attributesModule, propsModule, eventListenersModule]);

export default function main(opts: LobbyOpts) {
  let appVNode: VNode;
  const ctrl = new makeCtrl(opts, redraw);

  opts.appElement.replaceChildren();
  appVNode = patch(opts.appElement, appView(ctrl));
  opts.tableElement.replaceChildren();
  let tableVNode = patch(opts.tableElement, tableView(ctrl));

  function redraw() {
    if (!appVNode) return;
    appVNode = patch(appVNode, appView(ctrl));
    tableVNode = patch(tableVNode, tableView(ctrl));
  }

  makeCarousel({ selector: '.lobby__blog', itemWidth: 192, pauseFor: 10 });
  faixaCne();
  return ctrl;
}

// showdrez-play: faixa da CNE (Chess ID). Vem escondida do servidor; aparece se a pessoa não fechou antes.
function faixaCne() {
  const el = document.querySelector<HTMLElement>('.lobby__cne');
  if (!el) return;
  const chave = 'showdrez.cne.faixa.fechada';
  try {
    if (localStorage.getItem(chave)) return el.remove();
  } catch {}
  el.classList.remove('none');
  el.querySelector('.lobby__cne__fechar')?.addEventListener('click', () => {
    try {
      localStorage.setItem(chave, '1');
    } catch {}
    el.remove();
  });
}
