// showdrez-play: no toque não existe "passar o mouse", então tocar no selinho de treinador (ou no escudo da equipe) mostra a dica
// (em vez de abrir o perfil; o nome ao lado continua abrindo). Com mouse vale o title normal.
const semMouse = window.matchMedia('(hover: none)');

export default function dicaSelo(): void {
  let balao: HTMLElement | undefined;
  let fim: number | undefined;

  const fecha = () => {
    clearTimeout(fim);
    balao?.remove();
    balao = undefined;
  };

  document.addEventListener(
    'click',
    e => {
      fecha();
      const selo = (e.target as Element | null)?.closest?.<HTMLElement>('.uselo, .uescudo');
      const toque = (e as PointerEvent).pointerType
        ? (e as PointerEvent).pointerType === 'touch'
        : semMouse.matches;
      // nas sugestões de nome o toque escolhe a pessoa
      if (!selo?.title || !toque || selo.closest('.complete-result')) return;
      e.preventDefault();
      e.stopPropagation();
      balao = document.createElement('div');
      balao.className = 'dica-selo';
      balao.role = 'status';
      balao.textContent = selo.title;
      document.body.append(balao);
      const s = selo.getBoundingClientRect(),
        b = balao.getBoundingClientRect();
      const x = Math.min(Math.max(8, s.left + s.width / 2 - b.width / 2), window.innerWidth - b.width - 8);
      balao.style.left = `${Math.max(8, x)}px`;
      balao.style.top = `${s.bottom + 8 + b.height > window.innerHeight ? s.top - b.height - 8 : s.bottom + 8}px`;
      fim = setTimeout(fecha, 4000);
    },
    true,
  );
  window.addEventListener('scroll', fecha, { passive: true, capture: true });
}
