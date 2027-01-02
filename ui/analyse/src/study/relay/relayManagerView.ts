import { memoize } from 'lib';
import { licon } from 'lib/licon';
import { tres } from 'lib/tres';
import { hl, bind, onInsert, dataIcon, type MaybeVNode } from 'lib/view';

import type StudyCtrl from '../studyCtrl';
import { studySideNodes } from '../studyView';
import type { LogEvent } from './interfaces';
import type RelayCtrl from './relayCtrl';

export default function (ctrl: RelayCtrl, study: StudyCtrl): MaybeVNode {
  const contributor = study.members.canContribute();
  const sync = ctrl.data.sync;
  return contributor || study.data.admin
    ? hl('div.relay-admin__container', [
        contributor &&
          hl('div.relay-admin', { hook: onInsert(_ => site.asset.loadCss({ key: 'analyse.relay-admin' })) }, [
            hl('h2', [
              hl(
                'span.text',
                { attrs: dataIcon(licon.RadioTower) },
                tres('Painel da transmissão', 'Broadcast manager', 'Panel de la transmisión'),
              ),
              hl('a', {
                attrs: { href: `/broadcast/round/${study.data.id}/edit`, 'data-icon': licon.Gear },
              }),
            ]),
            sync?.url || sync?.ids || sync?.urls || sync?.users
              ? (sync.ongoing ? stateOn : stateOff)(ctrl)
              : statePush(ctrl),
            renderLog(ctrl),
          ]),
        (contributor || study.data.admin) && studySideNodes(study, false),
      ])
    : undefined;
}

const logSuccess = (e: LogEvent) =>
  e.moves
    ? [
        hl('strong', e.moves),
        e.moves > 1
          ? tres(' lances novos', ' new moves', ' jugadas nuevas')
          : tres(' lance novo', ' new move', ' jugada nueva'),
      ]
    : [tres('Nada de novo', 'Nothing new', 'Nada nuevo')];

function renderLog(ctrl: RelayCtrl) {
  const url = ctrl.data.sync?.url;
  const logLines = (ctrl.data.sync?.log || [])
    .slice(0)
    .reverse()
    .map(e => {
      const err =
        e.error && hl('a', url ? { attrs: { href: url, target: '_blank', rel: 'nofollow' } } : {}, e.error);
      return hl(
        'div' + (err ? '.err' : ''),
        { key: e.at, attrs: dataIcon(err ? licon.CautionCircle : licon.Checkmark) },
        [hl('div', [err ? [err] : logSuccess(e), hl('time', dateFormatter()(new Date(e.at)))])],
      );
    });
  if (ctrl.loading())
    logLines.unshift(
      hl('div.load', [
        hl('icon.ddloader'),
        tres('Consultando a fonte...', 'Polling source...', 'Consultando la fuente...'),
      ]),
    );
  return hl('div.log', logLines);
}

function stateOn(ctrl: RelayCtrl) {
  const sync = ctrl.data.sync;
  return hl(
    'button.state.on.clickable',
    { hook: bind('click', _ => ctrl.setSync(false)), attrs: dataIcon(licon.ChasingArrows) },
    [
      hl('span', [
        tres('Conectado ', 'Connected ', 'Conectado '),
        sync && [
          !!sync.delay &&
            tres(
              `com ${sync.delay}s de atraso `,
              `with ${sync.delay}s delay `,
              `con ${sync.delay}s de retraso `,
            ),
          sync.url
            ? [tres('a', 'to', 'a'), hl('br'), tres('um link', 'single URL source', 'un enlace')]
            : sync.ids
              ? [
                  tres('a', 'to', 'a'),
                  hl('br'),
                  sync.ids.length,
                  tres(' partida(s)', ' game(s)', ' partida(s)'),
                ]
              : sync.users
                ? [
                    tres('a', 'to', 'a'),
                    hl('br'),
                    sync.users.length > 4
                      ? `${sync.users.length} ${tres('jogadores', 'users', 'jugadores')}`
                      : sync.users.join(' '),
                  ]
                : sync.urls && [
                    tres('a', 'to', 'a'),
                    hl('br'),
                    sync.urls.length,
                    tres(' fontes', ' sources', ' fuentes'),
                  ],
          !!sync.filter && ` (${tres('rodada', 'round', 'ronda')} ${sync.filter})`,
          !!sync.slices && ` (${tres('mesas', 'slice', 'tableros')} ${sync.slices})`,
        ],
      ]),
    ],
  );
}

const stateOff = (ctrl: RelayCtrl) =>
  hl(
    'button.state.off.clickable',
    { hook: bind('click', _ => ctrl.setSync(true)), attrs: dataIcon(licon.PlayTriangle) },
    [hl('span.fat', tres('Conectar à fonte', 'Connect to source', 'Conectar a la fuente'))],
  );

const statePush = (ctrl: RelayCtrl) =>
  hl('div.state.push', { attrs: dataIcon(licon.UploadCloud) }, [
    hl('span', [
      tres('Esperando lances pela API', 'Listening to API', 'Esperando jugadas por la API'),
      hl('br'),
      hl('small', [
        hl(
          'a',
          { attrs: { href: `/broadcast/round/${ctrl.round.id}/edit` } },
          tres('Ver o endereço de envio', 'See the push address', 'Ver la dirección de envío'),
        ),
      ]),
    ]),
  ]);

const dateFormatter = memoize(
  () =>
    new Intl.DateTimeFormat(site.displayLocale, {
      month: 'short',
      day: 'numeric',
      hour: 'numeric',
      minute: 'numeric',
      second: 'numeric',
    }).format,
);
