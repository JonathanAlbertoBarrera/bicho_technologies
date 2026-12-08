<script lang="ts">
  import ColaArt from './ColaArt.svelte';
  import ServiceArt from './ServiceArt.svelte';
  import type { Station } from './businesses';
  import { alternativePrice, coffeePrice, colaDiscount, colaPrice, colas, produce, type Answers, type ZoneId } from './retail-demo';

  let { zone, station, answers, close }: { zone: ZoneId; station?: Station; answers: Answers; close: () => void } = $props();
  const money = new Intl.NumberFormat('es-MX', { style: 'currency', currency: 'MXN', maximumFractionDigits: 2 });
  const fruit = $derived(answers.service === 'Fruta y verdura');
  const frequency = $derived(Number(answers.frequency ?? 0));
  const willingness = $derived(answers.acceptPrice === 'Sí' ? coffeePrice : Number(answers.price ?? coffeePrice));
  const coffee = $derived.by(() => {
    const demand = [18, 20, 25].map((price) => ({
      price,
      stock: (price >= 25 ? 55 : price >= 20 ? 93 : 105) + (!fruit && willingness >= price ? frequency : 0),
    }));
    return demand.map((item) => ({ ...item, profit: item.stock * (item.price - 13) }))
      .sort((a, b) => b.profit - a.profit)[0];
  });
  const topProduce = $derived(produce.map((name, index) => ({
    name, votes: [20, 18, 12, 11, 8, 8, 6, 5, 4, 3, 3, 2][index] + Number(Array.isArray(answers.produce) && answers.produce.includes(name)),
  })).sort((a, b) => b.votes - a.votes).slice(0, 5));
  const serviceVotes = $derived([
    { label: 'Café de máquina' as const, votes: 26 + Number(!fruit), stock: coffee.stock, profit: coffee.profit },
    { label: 'Fruta y verdura' as const, votes: 23 + Number(fruit), stock: 46 + (fruit ? frequency : 0), profit: (46 + (fruit ? frequency : 0)) * 9 },
  ].sort((a, b) => b.votes - a.votes));

  const drinkScenarios = $derived.by(() => {
    const discountIntent = answers.discount === 'Sí, frecuentemente' ? 2 : answers.discount === 'Sí, ocasionalmente' ? 0.5 : 0;
    const otherPrice = answers.alternativePrice === 'No' ? Number(answers.price ?? alternativePrice) : alternativePrice;
    const otherIntent = answers.alternative === 'Sí' && otherPrice > 12 ? 3 : 0;
    return [
      { ...colas[1], action: 'Aplicar descuento', stock: 3 + discountIntent, price: colaPrice - colaDiscount },
      { ...colas[2], action: 'Probar el lanzamiento', stock: 2 + otherIntent, price: otherIntent ? otherPrice : alternativePrice },
      { ...colas[0], action: 'Reforzar inventario', stock: 4, price: null },
    ].sort((a, b) => b.stock - a.stock);
  });
  const drinkReasons = $derived([
    { label: 'Precio', answer: 'Prefiero la cola más accesible', votes: 15 },
    { label: 'Gusto personal', answer: 'Gusto personal', votes: 19 },
    { label: 'No conoce la marca', answer: 'No conozco la otra marca', votes: 9 },
    { label: 'Otro motivo', answer: 'Otro motivo', votes: 6 },
  ].map((item) => ({ ...item, votes: item.votes + Number(answers.reason === item.answer) })).sort((a, b) => b.votes - a.votes));
</script>

{#snippet bar(label: string, value: number, max: number, unit: string)}
  <div class="bar">
    <div><span>{label}</span><strong>{value} <small>{unit}</small></strong></div>
    <div class="track" aria-hidden="true"><span style:width={value / max * 100 + '%'}></span></div>
  </div>
{/snippet}

<aside id="reporte" class="report" tabindex="-1" aria-label="Reporte de la estación">
  <header>
    <h2>{station?.name}</h2>
    <button type="button" aria-label="Cerrar reporte" onclick={close}>×</button>
  </header>
  {#if station?.question}
    <section>
      <h3>{station.question.text}</h3>
      {#each station.question.options as choice (choice)}
        {@const votes = Number(answers.response === choice)}
        {@render bar(choice, votes, 1, votes === 1 ? 'voto' : 'votos')}
      {/each}
    </section>
    <p class="sample-note">1 respuesta en este recorrido</p>
  {:else if zone === 'novedades'}
    <section>
      <h3>{serviceVotes[0].votes === serviceVotes[1].votes ? 'Empate en preferencia' : 'Mayor preferencia · ' + serviceVotes[0].label}</h3>
      {#each serviceVotes as item (item.label)}
        <div class="illustrated">
          <ServiceArt service={item.label} />
          {@render bar(item.label, item.votes, 50, 'votos')}
        </div>
      {/each}
    </section>
    <section>
      <h3>Proyección semanal</h3>
      <table>
        <thead><tr><th>Servicio</th><th>Stock</th><th>Ganancia bruta</th></tr></thead>
        <tbody>
          {#each serviceVotes as item (item.label)}
            <tr><th scope="row">{item.label}</th><td>{item.stock} {item.label === 'Café de máquina' ? 'tazas' : 'canastas'}</td><td>{money.format(item.profit)}</td></tr>
          {/each}
        </tbody>
      </table>
    </section>
    <section class="recommendation"><h3>Precio sugerido · Café</h3><strong>{money.format(coffee.price)} MXN</strong></section>
    <section>
      <h3>Top 5 · Fruta y verdura</h3>
      <ol>{#each topProduce as item (item.name)}<li>{item.name}<span>{item.votes} votos</span></li>{/each}</ol>
    </section>
    <details><summary>Supuestos</summary><p>49 encuestas simuladas más tu respuesta. Café estima ventas según precios aceptados y un costo de $13 por taza. Fruta y verdura estima una canasta por visita y $9 de margen por canasta.</p></details>
  {:else if zone === 'bebidas'}
    <section>
      <h3>¿Por qué se compra menos la Cola #2 · Ola?</h3>
      {#each drinkReasons as item (item.label)}
        {@render bar(item.label, item.votes, 50, 'votos')}
      {/each}
    </section>
    <section>
      <h3>Ventas adicionales estimadas por semana</h3>
      {#each drinkScenarios as scenario (scenario.id)}
        <div class="illustrated">
          <ColaArt id={scenario.id} size={51} />
          <div class="scenario">
            {@render bar(scenario.name, scenario.stock, 6, 'unid.')}
            <p>{scenario.action}</p>
          </div>
        </div>
      {/each}
    </section>
    <section class="recommendation">
      <h3>Acción con mayor potencial</h3><strong>{drinkScenarios[0].action} · {drinkScenarios[0].name}</strong>
      {#if drinkScenarios[0].price !== null}<p>Precio sugerido · {money.format(drinkScenarios[0].price)} MXN</p>{/if}
    </section>
    <details><summary>Supuestos</summary><p>Escenarios simulados sobre una misma semana. La intención frecuente suma 2 unidades, la ocasional 0.5 y la alternativa 3 si el precio supera el costo supuesto de $12. El stock de Cola Faro parte de 4 ventas perdidas por falta de producto.</p></details>
  {:else}
    <section>
      <h3>Atención de los colaboradores en caja</h3>
      {@render bar('Muy bueno', 31 + Number(answers.wait === 'Muy bueno'), 50, 'votos')}
      {@render bar('Bueno', 12 + Number(answers.wait === 'Bueno'), 50, 'votos')}
      {@render bar('Por mejorar', 6 + Number(answers.wait === 'Por mejorar'), 50, 'votos')}
    </section>
  {/if}
</aside>

<style>
  .report { position: relative; padding: 15px; min-width: 0; background: var(--bg-main); border-left: 1px solid var(--border-subtle); }
  header { display: grid; grid-template-columns: 44px minmax(0, 1fr) 44px; align-items: center; gap: 6px; margin-bottom: 11px; }
  h2 { grid-column: 2; text-align: center; color: var(--text-main); margin: 0; font-size: 1.55rem; line-height: 1.15; }
  header button { width: 44px; height: 44px; border-radius: 9px; border: 1px solid var(--border-subtle); color: var(--text-main); background: var(--bg-sunken); font-size: 1.5rem; line-height: 1; }
  section { margin-bottom: 8px; border: 1px solid var(--border-subtle); border-radius: 10px; background: var(--bg-sunken); padding: 7px 10px; }
  h3 { margin: 0 0 4px; color: var(--accent-mint); font-size: .98rem; line-height: 1.15; }
  .bar + .bar { margin-top: 5px; }
  .illustrated { display: grid; grid-template-columns: 48px minmax(0, 1fr); align-items: center; gap: 7px; padding-block: 5px; }
  .illustrated + .illustrated { border-top: 1px solid var(--border-subtle); }
  .illustrated :global(svg) { max-width: 100%; height: auto; justify-self: center; }
  .illustrated + .illustrated .track span { background: var(--brand-blue); }
  .scenario p { color: var(--text-muted); margin: 2px 0 0; font-size: .83rem; }
  .sample-note { color: var(--text-muted); margin: 3px 0 0; font-size: .9rem; }
  .bar > div:first-child, li { display: flex; justify-content: space-between; gap: 6px; font-size: .98rem; }
  .bar strong { color: var(--accent-cyan); white-space: nowrap; font-weight: 400; }
  .track { height: 5px; border-radius: 9px; background: var(--border-subtle); overflow: hidden; }
  .track span { display: block; height: 100%; background: var(--accent-mint); border-radius: inherit; }
  .bar + .bar .track span { background: var(--brand-blue); }
  table { width: 100%; border-collapse: collapse; font-size: .85rem; }
  th, td { padding: 3px 2px; text-align: left; border-bottom: 1px solid var(--border-subtle); }
  thead th { color: var(--text-muted); }
  tr > :last-child { text-align: right; white-space: nowrap; }
  tbody th { font-weight: 400; }
  ol { margin: 2px 0 0; padding-left: 0; counter-reset: rank; }
  li { counter-increment: rank; }
  li::before { content: counter(rank) "."; color: var(--accent-mint); }
  li span { margin-left: auto; color: var(--text-muted); }
  .recommendation { background: var(--bg-surface); }
  .recommendation strong { color: var(--highlight-yellow); font-size: 1.12rem; }
  .recommendation p, details p { margin: 2px 0; font-size: .87rem; color: var(--text-muted); }
  details summary { color: var(--accent-cyan); cursor: pointer; font-size: .9rem; }
  @media (max-width: 760px) {
    .report { border-left: 0; border-top: 1px solid var(--border-subtle); }
  }
</style>
