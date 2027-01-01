import { type Attrs, h, type VNode, type VNodeData } from 'snabbdom';

import { tres } from '../tres';
import { type MaybeVNodes } from './snabbdom';

export type AnyUser = {
  name: string;
  online?: boolean; // light up .line
  attrs?: Attrs;
  title?: string;
  selo?: string; // showdrez-play: selo de treinador
  flair?: Flair;
  ratingDiff?: number;
  line?: boolean; // display i.line, true by default
  patronColor?: PatronColor; // turn i.line into a patron wing
  moderator?: boolean; // turn i.line into a mod icon
  rating?: number;
  provisional?: boolean;
  brackets?: boolean; // display the rating in brackets/parentheses, true by default
};

export const userLink = (u: AnyUser): VNode =>
  h('a', userLinkData(u), [userLine(u), ...fullName(u), u.rating && ` ${userRating(u)} `]);

export const profileUrl = (name: string): string => `/@/${name}`;

export const userLinkData = (u: AnyUser): VNodeData => ({
  // can't be inlined because of thunks
  class: { 'user-link': true, ulpt: u.name !== 'ghost', online: !!u.online },
  attrs: { href: profileUrl(u.name), ...u.attrs },
});

export const userFlair = (u: Pick<AnyUser, 'flair'>): VNode | undefined =>
  u.flair ? h('img.uflair', { attrs: { src: site.asset.flairSrc(u.flair) } }) : undefined;

export const userLine = (u: Pick<AnyUser, 'line' | 'patronColor' | 'moderator'>): VNode | undefined =>
  u.line !== false
    ? h('icon.line', {
        class: {
          patron: !!u.patronColor,
          moderator: !!u.moderator,
          ...(u.patronColor ? { [`paco${u.patronColor}`]: true } : {}),
        },
        attrs: u.patronColor
          ? { title: tres('Apoiador do Showdrez', 'Showdrez Patron', 'Mecenas de Showdrez') }
          : {},
      })
    : undefined;

// showdrez-play: siglas brasileiras SÓ na tela e só em português; nos outros idiomas, a internacional.
// API, JSON e PGN seguem sempre com o código internacional.
// A mesma tabela existe no servidor em modules/core/src/main/TituloBr.scala.
const titulosBr: Record<string, [string, string]> = {
  GM: ['GM', tres('Grande Mestre', 'Grandmaster', 'Gran Maestro')],
  IM: ['MI', tres('Mestre Internacional', 'International Master', 'Maestro Internacional')],
  FM: ['MF', tres('Mestre FIDE', 'FIDE Master', 'Maestro FIDE')],
  CM: ['CM', tres('Candidato a Mestre', 'Candidate Master', 'Candidato a Maestro')],
  NM: ['MN', tres('Mestre Nacional', 'National Master', 'Maestro Nacional')],
  WGM: ['GMF', tres('Grande Mestre Feminina', 'Woman Grandmaster', 'Gran Maestra Femenina')],
  WIM: [
    'MIF',
    tres('Mestre Internacional Feminina', 'Woman International Master', 'Maestra Internacional Femenina'),
  ],
  WFM: ['MFF', tres('Mestre FIDE Feminina', 'Woman FIDE Master', 'Maestra FIDE Femenina')],
  WCM: ['WCM', tres('Candidata a Mestre', 'Woman Candidate Master', 'Candidata a Maestra')],
  WNM: ['MNF', tres('Mestre Nacional Feminina', 'Woman National Master', 'Maestra Nacional Femenina')],
};
export const displayTitle = (title: string): string => tres(titulosBr[title]?.[0] ?? title, title, title);
export const displayTitleName = (title: string): string | undefined => titulosBr[title]?.[1];

// "NM Fulano" -> "MN Fulano" (em português): o lila-ws (oficial) manda título e nome juntos, com o código internacional
export const displayTitledName = (s: string): string => {
  const i = s.indexOf(' ');
  return i > 0 && titulosBr[s.slice(0, i)] ? displayTitle(s.slice(0, i)) + s.slice(i) : s;
};

export const userTitle = ({ title }: Pick<AnyUser, 'title'>): VNode | undefined =>
  title
    ? h(
        'span.utitle',
        title === 'BOT'
          ? { attrs: { 'data-bot': true } }
          : { attrs: { title: displayTitleName(title) ?? '' } },
        [displayTitle(title), '\xa0'],
      )
    : undefined;

// showdrez-play: selo de treinador, depois do nome. Mesma tabela de modules/core/src/main/SeloTreinador.scala.
const selosTreinador: Record<string, string> = {
  FST: tres(
    'Treinador Sênior FIDE — verificado',
    'FIDE Senior Trainer — verified',
    'Entrenador Sénior FIDE — verificado',
  ),
  FT: tres('Treinador FIDE — verificado', 'FIDE Trainer — verified', 'Entrenador FIDE — verificado'),
  FI: tres('Instrutor FIDE — verificado', 'FIDE Instructor — verified', 'Instructor FIDE — verificado'),
  NI: tres(
    'Instrutor Nacional — verificado',
    'National Instructor — verified',
    'Instructor Nacional — verificado',
  ),
  DI: tres(
    'Instrutor de Desenvolvimento — verificado',
    'Developmental Instructor — verified',
    'Instructor de Desarrollo — verificado',
  ),
  PROF: tres(
    'Professor de xadrez — verificado pelo Showdrez',
    'Chess teacher — verified by Showdrez',
    'Profesor de ajedrez — verificado por Showdrez',
  ),
};
export const displaySelo = (selo?: string): string | undefined => selo && selosTreinador[selo];

export const userSelo = ({ selo }: Pick<AnyUser, 'selo'>): VNode | undefined =>
  displaySelo(selo) ? h('span.uselo', { attrs: { title: displaySelo(selo)! } }, selo) : undefined;

// a conta de sistema continua se chamando "lichess" no banco; na tela é a equipe do Showdrez
export const displayName = (name: string): string =>
  name.toLowerCase() === 'lichess' ? tres('Equipe Showdrez', 'Showdrez team', 'Equipo Showdrez') : name;

export const fullName = (u: AnyUser): MaybeVNodes => [
  userTitle(u),
  displayName(u.name),
  userSelo(u),
  userFlair(u),
];

export const userRating = (u: Pick<AnyUser, 'rating' | 'provisional' | 'brackets'>): string | undefined => {
  if (u.rating) {
    const rating = `${u.rating}${u.provisional ? '?' : ''}`;
    return u.brackets !== false ? `(${rating})` : rating;
  }
  return undefined;
};

export const ratingDiff = ({ ratingDiff }: Pick<AnyUser, 'ratingDiff'>): VNode | undefined =>
  ratingDiff === 0
    ? h('span', '±0')
    : ratingDiff && ratingDiff > 0
      ? h('good', '+' + ratingDiff)
      : ratingDiff && ratingDiff < 0
        ? h('bad', '−' + -ratingDiff)
        : undefined;
