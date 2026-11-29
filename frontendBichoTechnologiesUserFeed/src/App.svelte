<script lang="ts">
  import { tick } from 'svelte';
  import logo from './assets/logoBicho_Tec.webp';
  import StoreViewport from './lib/StoreViewport.svelte';
  import RetailReport from './lib/RetailReport.svelte';
  import ServiceArt from './lib/ServiceArt.svelte';
  import { surveyFor, zones, type Answers, type ZoneId } from './lib/retail-demo';

  let selected = $state<ZoneId>('novedades');
  let answering = $state<ZoneId>('novedades');
  let completed = $state<Partial<Record<ZoneId, Answers>>>({});
  let report = $state<ZoneId | null>(null);
  let route = $state(0);
  let draft = $state<Answers>({});
  let questionIndex = $state(0);
  let option = $state('');
  let choices = $state<string[]>([]);
  let phoneOpen = $state(false);
  let phone: HTMLDialogElement;
  let viewport = $state<StoreViewport>();
  const survey = $derived(zones.find((zone) => zone.id === answering)!);
  const question = $derived(surveyFor(answering, draft)[questionIndex]);
  const reportAnswers = $derived(report ? completed[report] : undefined);
  const valid = $derived(question?.kind === 'produce' ? choices.length === 5 : option !== '');
  const finalQuestion = $derived(valid && questionIndex + 1 === surveyFor(answering, {
    ...draft, [question.id]: question.kind === 'produce' ? choices : option,
  }).length);

  function openSurvey(id: ZoneId) {
    if (completed[id] || phone.open) return;
    answering = id;
    report = null;
    questionIndex = 0;
    draft = {};
    option = '';
    choices = [];
    phone.showModal();
    phoneOpen = true;
  }

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (!valid || !question) return;
    const next = { ...draft, [question.id]: question.kind === 'produce' ? [...choices] : option };
    draft = next;
    if (questionIndex + 1 < surveyFor(answering, next).length) {
      questionIndex++;
      option = '';
      choices = [];
      await tick();
      document.getElementById('encuesta-titulo')?.focus();
      return;
    }
    completed[answering] = next;
    phone.close();
    report = answering;
    await tick();
    document.getElementById('reporte')?.focus();
  }

  async function closeReport() {
    report = null;
    await tick();
    viewport?.focusControls();
  }

  function restart() {
    report = null;
    completed = {};
    selected = 'novedades';
    route++;
  }
</script>

<header class="topbar">
  <div class="layout topbar-inner">
    <a class="brand" href="#inicio"><img src={logo} width="42" height="42" alt="" /> Bicho Technologies</a>
    <a class="top-action" href="#tienda">Recorrer tienda ↗</a>
  </div>
</header>

<main id="inicio" class="layout">
  <section class="intro" aria-labelledby="titulo">
    <p>Inteligencia para negocios</p>
    <h1 id="titulo">Tu tienda tiene <em>respuestas.</em></h1>
    <div>Camina por la tienda, responde como cliente y mira cómo cambian los resultados.</div>
  </section>

  <section class="studio" id="tienda" aria-labelledby="tienda-titulo">
    <header class="studio-heading">
      <h2 id="tienda-titulo">Explora la tienda</h2>
      <div class="studio-actions"><span>Datos simulados</span><button onclick={restart}>↻ Reiniciar recorrido</button></div>
    </header>
    <div class="studio-grid" class:with-report={report !== null}>
      {#key route}
        <StoreViewport bind:this={viewport} {selected} {phoneOpen} {completed} select={(id) => (selected = id)} interact={openSurvey} />
      {/key}
      {#if report && reportAnswers}
        <RetailReport zone={report} answers={reportAnswers} close={closeReport} />
      {/if}
    </div>
  </section>
</main>

<footer class="layout">
  <span>Bicho Technologies</span><a href="?componentes">Ver catálogo de componentes ↗</a>
</footer>

<dialog bind:this={phone} onclose={() => (phoneOpen = false)} aria-labelledby="encuesta-titulo">
  <div class="phone-screen">
    <header>
      <span>{survey.name}</span>
      <form method="dialog"><button aria-label="Cerrar encuesta">×</button></form>
    </header>
    {#key question.id}
      <form class="question" onsubmit={submit}>
        <p class="progress">Pregunta {questionIndex + 1}</p>
        {#if answering === 'bebidas' && questionIndex === 0}
          <p class="receipt">En tu ticket aparece Cola Faro.</p>
        {/if}
        <h2 id="encuesta-titulo" tabindex="-1">{question.text}</h2>
        {#if question.kind === 'number' || question.kind === 'price'}
          <label class="numeric">
            <span>{question.kind === 'price' ? 'Precio en MXN' : draft.service === 'Fruta y verdura' ? 'Días por semana (0 a 7)' : 'Veces por semana'}</span>
            <input type="number" inputmode={question.kind === 'price' ? 'decimal' : 'numeric'} min={question.kind === 'price' ? 0.01 : 0} max={question.kind === 'number' && draft.service === 'Fruta y verdura' ? 7 : undefined} step={question.kind === 'price' ? 0.01 : 1} value={option} oninput={(event) => (option = event.currentTarget.value)} required />
          </label>
        {:else}
          <fieldset aria-labelledby="encuesta-titulo" class:services={question.kind === 'services'} class:produce={question.kind === 'produce'}>
            {#if question.kind === 'produce'}
              <p class="counter" aria-live="polite">{choices.length} de 5 seleccionados</p>
            {/if}
            {#each question.options ?? [] as label (label)}
              <label>
                {#if question.kind === 'produce'}
                  <input type="checkbox" checked={choices.includes(label)} disabled={choices.length === 5 && !choices.includes(label)} onchange={(event) => {
                    choices = event.currentTarget.checked ? [...choices, label] : choices.filter((item) => item !== label);
                  }} />
                {:else}
                  <input type="radio" name="opcion" value={label} checked={option === label} onchange={() => (option = label)} required />
                {/if}
                {#if question.kind === 'services' && (label === 'Fruta y verdura' || label === 'Café de máquina')}
                  <ServiceArt service={label} />
                {/if}
                <span>{label}</span>
              </label>
            {/each}
          </fieldset>
        {/if}
        <button class="primary" disabled={!valid}>{finalQuestion ? 'Enviar respuestas' : 'Continuar'} <span aria-hidden="true">→</span></button>
      </form>
    {/key}
  </div>
</dialog>
<style>
  :global(a) { color: inherit; text-decoration: none; }
  :global(button) { cursor: pointer; }
  :global(:focus-visible) { outline: 2px solid var(--accent-cyan); outline-offset: 3px; }
  .layout { width: min(1330px, calc(100% - 64px)); margin-inline: auto; }
  .topbar { border-bottom: 1px solid var(--border-subtle); background: var(--bg-sunken); }
  .topbar-inner { min-height: 66px; display: flex; align-items: center; justify-content: space-between; gap: 12px; }
  .brand { display: flex; align-items: center; gap: 9px; font-size: 1.22rem; }
  .brand img { object-fit: contain; background: var(--bg-main); border-radius: 9px; padding: 3px; }
  .top-action { border: 1px solid var(--border-subtle); border-radius: 8px; padding: 4px 11px; color: var(--accent-mint); white-space: nowrap; }
  .intro { padding-block: 25px 23px; }
  .intro p { margin: 0; color: var(--accent-mint); }
  h1 { margin: 0; font-size: clamp(2.65rem, 6.5vw, 5.55rem); line-height: 1.02; }
  h1 em { font-style: normal; color: var(--accent-cyan); }
  .intro div { margin-top: 8px; color: var(--text-muted); }
  .studio { overflow: hidden; border: 1px solid var(--border-subtle); border-radius: 18px; background: var(--bg-sunken); }
  .studio-heading { display: flex; justify-content: space-between; align-items: center; gap: 12px; padding: 10px 17px; border-bottom: 1px solid var(--border-subtle); }
  .studio-heading h2 { margin: 0; font-size: 1.28rem; }
  .studio-heading span { color: var(--highlight-yellow); font-size: .91rem; }
  .studio-grid { display: grid; grid-template-columns: minmax(0, 1fr); }
  .studio-grid.with-report { grid-template-columns: minmax(0, 1fr) minmax(325px, 370px); }
  .studio-actions { display: flex; align-items: center; gap: 10px; }
  .studio-actions button { border: 1px solid var(--border-subtle); color: var(--text-main); background: var(--bg-main); border-radius: 8px; padding: 7px 9px; font-size: .89rem; }
  .receipt { margin: 0 0 6px; color: var(--highlight-yellow); }
  .numeric { display: grid; gap: 4px; }
  .numeric input { min-height: 46px; width: 100%; border-radius: 8px; border: 1px solid var(--border-subtle); background: var(--bg-sunken); color: var(--text-main); font-size: 1.15rem; padding: 6px 10px; }
  fieldset.services, fieldset.produce { grid-template-columns: 1fr 1fr; }
  fieldset.services label { display: grid; gap: 2px; grid-template-rows: auto auto auto; justify-items: center; text-align: center; }
  fieldset.services :global(svg) { width: 100%; height: auto; }
  fieldset.produce label { padding: 5px; }
  fieldset.produce label:has(:disabled) { opacity: .48; cursor: default; }
  .counter { grid-column: 1 / -1; margin: 0; color: var(--accent-mint); }
  footer { display: flex; justify-content: space-between; gap: 10px; padding-block: 20px; color: var(--text-muted); font-size: .96rem; }
  footer a:hover { text-decoration: underline; }
  dialog { width: min(345px, calc(100% - 28px)); max-height: calc(100% - 30px); padding: 8px; border: 1px solid var(--accent-mint); border-radius: 32px; color: var(--text-main); background: var(--bg-sunken); box-shadow: 0 20px 60px #0008; }
  dialog[open] { animation: phone-in .22s ease-out; }
  dialog::backdrop { background: #09172688; }
  @keyframes phone-in { from { opacity: 0; transform: translateY(42px) scale(.82); } }
  @media (prefers-reduced-motion: reduce) { dialog[open] { animation: none; } }
  .phone-screen { overflow: hidden; border-radius: 24px; background: var(--bg-surface); }
  .phone-screen header { display: flex; align-items: center; justify-content: space-between; padding: 12px 15px 8px; border-bottom: 1px solid var(--border-subtle); color: var(--accent-mint); }
  .phone-screen header button { width: 35px; height: 35px; color: var(--text-main); border: 1px solid var(--border-subtle); border-radius: 8px; background: var(--bg-sunken); font-size: 1.25rem; }
  .question { padding: 16px; }
  .question h2 { margin: 0 0 14px; color: var(--text-main); line-height: 1.16; font-size: 1.6rem; }
  .progress { margin: 0 0 5px; color: var(--accent-mint); font-size: .95rem; }
  fieldset { border: 0; padding: 0; margin: 0; display: grid; gap: 7px; }
  fieldset label { display: flex; align-items: center; gap: 8px; border: 1px solid var(--border-subtle); border-radius: 8px; padding: 8px; cursor: pointer; }
  fieldset label:has(input:checked) { background: var(--bg-sunken); border-color: var(--accent-mint); }
  fieldset input { accent-color: var(--accent-mint); }
  .primary { display: flex; justify-content: space-between; width: 100%; margin-top: 14px; border: 0; border-radius: 8px; padding: 8px 12px; background: var(--accent-mint); color: var(--bg-sunken); font-size: 1rem; }
  .primary:disabled { opacity: .55; cursor: default; }
  @media (max-width: 760px) {
    .layout { width: calc(100% - 24px); }
    .studio-grid.with-report { grid-template-columns: 1fr; }
    .studio-actions { gap: 5px; }
    .studio-actions > span { display: none; }
  }
</style>
