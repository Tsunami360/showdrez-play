// showdrez-play: textos nossos, que não existem nas traduções do lila; outros idiomas veem inglês.
// O mesmo que tres() em modules/coreI18n/src/main/i18n.scala.
const idioma = (globalThis.document?.documentElement?.lang ?? '').slice(0, 2);

export const tres = (pt: string, en: string, es: string): string =>
  idioma === 'pt' ? pt : idioma === 'es' ? es : en;
