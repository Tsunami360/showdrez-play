// showdrez-play: no formulário da arena, "Vale para" só oferece as temporadas da equipe escolhida,
// e some quando o torneio não é de uma equipe com temporada aberta. No suíço a equipe já está definida.
export default function valePara(): void {
  const vale = document.querySelector<HTMLSelectElement>('#vale-para');
  const equipe = document.querySelector<HTMLSelectElement>('select[name="conditions.teamMember.teamId"]');
  if (!vale || !equipe) return;
  const opcoes = Array.from(vale.options);
  const ajusta = () => {
    const servem = opcoes.filter(o => !o.value || o.dataset.equipe === equipe.value);
    const escolhida = vale.value;
    vale.replaceChildren(...servem);
    vale.value = servem.some(o => o.value === escolhida) ? escolhida : '';
    vale.closest('.vale-para')?.classList.toggle('none', servem.length < 2);
  };
  equipe.addEventListener('change', ajusta);
  ajusta();
}
