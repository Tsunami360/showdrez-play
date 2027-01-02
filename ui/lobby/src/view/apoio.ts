// showdrez-play: cartão discreto "Ajude o Showdrez", que a pessoa pode fechar. O pagamento é no showdrez.com.br.
import { storage } from 'lib/storage';
import { tres } from 'lib/tres';
import { bind, hl } from 'lib/view';

// mesmo endereço em modules/web/src/main/ui/lobby.scala
const url = 'https://showdrez.com.br/apoie';
const fechado = storage.boolean('showdrez.apoio.cartao.fechado');

export const mostraApoio = (): boolean => !document.body.classList.contains('kid') && !fechado.get();

export const apoio = (redraw: () => void) =>
  hl('div.lobby__instalar.lobby__apoio', { key: 'apoio' }, [
    hl('div.lobby__instalar__texto', [
      hl(
        'strong',
        tres(
          'Ajude o Showdrez a continuar grátis',
          'Help keep Showdrez free',
          'Ayuda a que Showdrez siga gratis',
        ),
      ),
    ]),
    hl(
      'a.lobby__instalar__botao',
      { attrs: { href: url, target: '_blank', rel: 'noopener' } },
      tres('Apoiar', 'Support', 'Apoyar'),
    ),
    hl(
      'button.lobby__instalar__fechar',
      {
        attrs: {
          type: 'button',
          title: tres('Fechar', 'Close', 'Cerrar'),
          'aria-label': tres('Fechar', 'Close', 'Cerrar'),
        },
        hook: bind('click', () => fechado.set(true), redraw),
      },
      '×',
    ),
  ]);
