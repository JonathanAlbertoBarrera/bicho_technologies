<script lang="ts">
  import { appPath } from '../appPath';
  import ThemePicker from '../auth/ThemePicker.svelte';
  import { readTheme, saveTheme, type Theme } from '../auth/theme';
  import '../auth/access-theme.css';
  let theme = $state(readTheme());
  function setTheme(value: Theme) { theme = value; saveTheme(value); }
  import { onMount, tick } from 'svelte';
  import logo from '../../assets/logoBicho_Tec.webp';
  import StoreViewport from './StoreViewport.svelte';
  import RetailReport from './RetailReport.svelte';
  import ServiceArt from './ServiceArt.svelte';
  import ColaArt from './ColaArt.svelte';
  import BusinessResearch from './BusinessResearch.svelte';
  import BusinessArt from './BusinessArt.svelte';
  import ContactSection from './ContactSection.svelte';
  import { businesses, type BusinessId } from './businesses';
  import { colas, surveyFor, type Answers, type ZoneId } from './retail-demo';

  let businessId = $state<BusinessId | null>(null);
  onMount(() => {
    if (location.hash) document.getElementById(location.hash.slice(1))?.scrollIntoView();
  });
  const business = $derived(businesses.find((item) => item.id === businessId));
  let selected = $state<ZoneId>('novedades');
  let answering = $state<ZoneId>('novedades');
  let records = $state<Partial<Record<BusinessId, Partial<Record<ZoneId, Answers>>>>>({});
  const completed = $derived(businessId ? records[businessId] ?? {} : {});
  let report = $state<ZoneId | null>(null);
  let route = $state(0);
  let draft = $state<Answers>({});
  let questionIndex = $state(0);
  let option = $state('');
  let choices = $state<string[]>([]);
  let phoneOpen = $state(false);
  let phone: HTMLDialogElement;
  let viewport = $state<StoreViewport>();
  const station = $derived(business?.stations.find((zone) => zone.id === answering));
  const reportStation = $derived(business?.stations.find((zone) => zone.id === report));
  const question = $derived(questions(draft)[questionIndex]);
  const reportAnswers = $derived(report ? completed[report] : undefined);
  const valid = $derived(question?.kind === 'produce' ? choices.length === 5 : option !== '');
  const finalQuestion = $derived(valid && questionIndex + 1 === questions({
    ...draft, [question.id]: question.kind === 'produce' ? choices : option,
  }).length);

  function questions(answers: Answers): ReturnType<typeof surveyFor> {
    return station?.question ? [station.question] : surveyFor(answering, answers);
  }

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
    if (!valid || !question || !businessId) return;
    const next = { ...draft, [question.id]: question.kind === 'produce' ? [...choices] : option };
    draft = next;
    if (questionIndex + 1 < questions(next).length) {
      questionIndex++;
      option = '';
      choices = [];
      await tick();
      document.getElementById('encuesta-titulo')?.focus();
      return;
    }
    records[businessId] = { ...completed, [answering]: next };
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
    if (businessId) records[businessId] = {};
    resetScene();
  }

  function resetScene() {
    report = null;
    selected = 'novedades';
    answering = 'novedades';
    questionIndex = 0;
    draft = {};
    option = '';
    choices = [];
    route++;
  }

  function chooseBusiness(id: BusinessId) {
    if (businessId === id) return;
    businessId = id;
    resetScene();
  }

</script>

<div class="access-page landing-theme" data-theme={theme}>
<header class="topbar">
  <div class="layout topbar-inner">
    <a class="brand" href="#inicio"><img src={logo} width="42" height="42" alt="" /> Bicho Technologies</a>
    <nav aria-label="Navegación principal">
      <a href="#modalidades">Tipos de investigación</a>
      <a href="#proceso">Así trabajamos contigo</a>
      <a href="#contacto">Contacto</a>
      <a class="sign-in" href={appPath('/acceso')}>Iniciar sesión</a>
      <ThemePicker {theme} onchange={setTheme} />
    </nav>
  </div>
</header>

<main id="inicio" class="layout">
  <section class="intro" aria-labelledby="titulo">
    <h1 id="titulo">Tu negocio tiene <em>respuestas.</em></h1>
    <p>Queremos mostrarte qué respuestas podemos darle a tus problemas.</p>
    <fieldset class="business-picker">
      <legend>Selecciona tu tipo de negocio</legend>
      {#each businesses as item (item.id)}
        <label class:chosen={businessId === item.id}>
          <input type="radio" name="negocio" checked={businessId === item.id} onchange={() => chooseBusiness(item.id)} />
          <BusinessArt kind={item.id} />
          <span>{item.label}</span>
        </label>
      {/each}
    </fieldset>
  </section>

  {#if business}
  <section class="studio" id="tienda" aria-labelledby="tienda-titulo">
    <header class="studio-heading">
      <h2 id="tienda-titulo">{business.scene}</h2>
      <div class="studio-actions"><button onclick={restart}>↻ Reiniciar recorrido</button></div>
    </header>
    <div class="studio-grid" class:with-report={report !== null}>
      {#key route}
        <StoreViewport bind:this={viewport} business={business.id} zones={business.stations} {selected} {phoneOpen} {completed} select={(id) => (selected = id)} interact={openSurvey} />
      {/key}
      {#if report && reportAnswers}
        <RetailReport zone={report} station={reportStation} answers={reportAnswers} close={closeReport} />
      {/if}
    </div>
  </section>
  {/if}
  <BusinessResearch context={business?.context} checklist={business?.checklist} />
  <ContactSection />
</main>

<footer class="layout">
  <span>Bicho Technologies</span><a href="?componentes">Ver catálogo de componentes ↗</a>
</footer>

<dialog bind:this={phone} onclose={() => (phoneOpen = false)} aria-labelledby="encuesta-titulo">
  <div class="phone-screen">
    <header>
      <span>{station?.name}</span>
      <form method="dialog"><button aria-label="Cerrar encuesta">×</button></form>
    </header>
    {#key question.id}
      <form class="question" onsubmit={submit}>
        <p class="progress">Pregunta {questionIndex + 1}</p>
        {#if businessId === 'tienda' && answering === 'bebidas' && questionIndex === 0}
          <p class="receipt">En tu ticket aparece la Cola #1 · Faro.</p>
        {:else if businessId === 'tienda' && answering === 'caja'}
          <p class="receipt">Evalúa el servicio brindado por nuestros colaboradores.</p>
        {/if}
        <h2 id="encuesta-titulo" tabindex="-1">{question.text}</h2>
        {#if question.colas}
          <div class="product-line">
            {#each question.colas as id (id)}
              <div><ColaArt {id} size={70} /><span>{colas[id - 1].name}</span></div>
            {/each}
          </div>
        {/if}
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

</div>

<style>
  .landing-theme { --bg-main: light-dark(#f0f5f5, #0d2136); --bg-surface: light-dark(#e0f0ee, #1b3e63); --bg-sunken: light-dark(#fff, #091726); --border-subtle: var(--admin-line); --highlight-yellow: light-dark(#795016, #fce496); --alert-coral: var(--admin-danger); background: var(--bg-main); }
  :global(a) { color: inherit; text-decoration: none; }
  :global(button) { cursor: pointer; }
  :global(:focus-visible) { outline: 2px solid var(--accent-cyan); outline-offset: 3px; }
  .layout { width: min(1330px, calc(100% - 64px)); margin-inline: auto; }
  .topbar { border-bottom: 1px solid var(--border-subtle); background: var(--bg-sunken); }
  .topbar-inner { min-height: 66px; display: flex; align-items: center; justify-content: space-between; gap: 12px; }
  .brand { display: flex; align-items: center; gap: 9px; font-size: 1.22rem; white-space: nowrap; }
  .brand img { object-fit: contain; background: var(--bg-main); border-radius: 9px; padding: 3px; }
  nav { display: flex; justify-content: center; flex-wrap: wrap; gap: 4px 16px; font-size: .96rem; }
  nav a { color: var(--accent-mint); display: grid; align-items: center; min-height: 38px; }
  nav a:hover { text-decoration: underline; }
  .sign-in { align-self: center; border: 1px solid var(--border-subtle); border-radius: 8px; background: var(--bg-surface); color: var(--accent-mint); font-size: .95rem; min-height: 37px; padding: 4px 9px; white-space: nowrap; }
  .intro { padding-block: clamp(25px, 5vw, 58px) 22px; text-align: center; }
  .intro p { margin: 9px 0 15px; color: var(--text-muted); }
  h1 { margin: 0; font-size: clamp(2.65rem, 6.5vw, 5.55rem); line-height: 1.02; }
  h1 em { font-style: normal; color: var(--accent-cyan); }
  .business-picker { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 8px; max-width: 960px; margin-inline: auto; }
  .business-picker legend { margin-bottom: 5px; color: var(--accent-mint); font-size: 1.04rem; }
  .business-picker label { position: relative; display: grid; grid-template-columns: minmax(0, 1fr); justify-items: center; align-content: center; gap: 1px; min-height: 107px; border-radius: 11px; background: var(--bg-sunken); text-align: center; line-height: 1.14; }
  .business-picker label.chosen { background: var(--bg-surface); border-color: var(--accent-mint); color: var(--accent-mint); }
  .business-picker input { position: absolute; top: 7px; right: 7px; }
  .business-picker label :global(svg) { width: 78px; max-width: 78%; }
  .studio { overflow: hidden; border: 1px solid var(--border-subtle); border-radius: 18px; background: var(--bg-sunken); }
  .studio-heading { display: grid; grid-template-columns: 1fr auto 1fr; align-items: center; gap: 12px; padding: 10px 17px; border-bottom: 1px solid var(--border-subtle); }
  .studio-heading h2 { grid-column: 2; text-align: center; margin: 0; font-size: 1.28rem; }
  .studio-actions { justify-self: end; }
  .studio-grid { display: grid; grid-template-columns: minmax(0, 1fr); }
  .studio-grid.with-report { grid-template-columns: minmax(0, 1fr) minmax(325px, 370px); }
  .studio-actions { display: flex; align-items: center; gap: 10px; }
  .studio-actions button { border: 1px solid var(--border-subtle); color: var(--text-main); background: var(--bg-main); border-radius: 8px; padding: 7px 9px; font-size: .89rem; }
  .receipt { margin: 0 0 6px; color: var(--highlight-yellow); }
  .product-line { display: flex; justify-content: center; gap: 8px; margin-bottom: 12px; }
  .product-line > div { flex: 1; display: grid; justify-items: center; padding: 5px 5px 8px; border: 1px solid var(--border-subtle); border-radius: 10px; background: var(--bg-main); color: var(--accent-mint); }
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
  .question h2 { margin: 0 0 14px; color: var(--text-main); text-align: center; line-height: 1.16; font-size: 1.6rem; }
  .progress { margin: 0 0 5px; color: var(--accent-mint); font-size: .95rem; }
  fieldset { border: 0; padding: 0; margin: 0; display: grid; gap: 7px; }
  fieldset label { display: flex; align-items: center; gap: 8px; border: 1px solid var(--border-subtle); border-radius: 8px; padding: 8px; cursor: pointer; }
  fieldset label:has(input:checked) { background: var(--bg-sunken); border-color: var(--accent-mint); }
  fieldset input { accent-color: var(--accent-mint); }
  .primary { display: flex; justify-content: space-between; width: 100%; margin-top: 14px; border: 0; border-radius: 8px; padding: 8px 12px; background: var(--accent-mint); color: var(--bg-sunken); font-size: 1rem; }
  .primary:disabled { opacity: .55; cursor: default; }
  @media (max-height: 620px) {
    .phone-screen header { padding-block: 7px; }
    .question { padding: 11px 14px; }
    .question h2 { font-size: 1.43rem; margin-bottom: 8px; }
    .product-line { margin-bottom: 7px; }
    .product-line :global(svg) { width: auto; height: 48px; }
    fieldset { gap: 5px; }
    fieldset label { padding-block: 6px; }
    .primary { margin-top: 9px; }
  }
  @media (max-width: 760px) {
    .layout { width: calc(100% - 24px); }
    .studio-grid.with-report { grid-template-columns: 1fr; }
    .studio-actions { gap: 5px; }
    .topbar-inner { flex-direction: column; justify-content: center; gap: 0; padding-block: 6px; }
  }
  @media (max-width: 570px) {
    nav { column-gap: 9px; }
    nav a, .sign-in { font-size: .9rem; }
    .studio-heading { grid-template-columns: 1fr; justify-items: center; gap: 4px; }
    .studio-heading h2 { grid-column: 1; }
    .studio-actions { justify-self: center; }
    .business-picker { grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 6px; }
    .business-picker label { min-height: 84px; padding: 5px; font-size: .95rem; }
    .business-picker label :global(svg) { width: 62px; }
    .business-picker input { top: 4px; right: 4px; }
  }
</style>
