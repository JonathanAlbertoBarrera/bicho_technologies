<script lang="ts">
  import BusinessArt from './BusinessArt.svelte';
  import { whenVisible } from './when-visible';
  let { context, checklist }: { context?: string; checklist?: readonly string[] } = $props();

  const steps = [
    { label: 'Objetivo', art: 'objetivo', title: 'Definimos la decisión contigo', text: 'En sesiones uno a uno, entendemos qué quieres saber y qué decisión tomarás con los resultados.' },
    { label: 'Diseño', art: 'muestra', title: 'Diseñamos el estudio', text: 'Preparamos las encuestas, definimos a quién consultar y cuántas respuestas buscamos. Acordamos el incentivo de participación dentro del presupuesto.' },
    { label: 'Análisis', art: 'analisis', title: 'Recopilamos y analizamos', text: 'Operamos las encuestas en nuestra plataforma y procesamos los datos. Revisamos los hallazgos contigo con el apoyo de nuestro equipo de análisis.' },
    { label: 'Hallazgos', art: 'hallazgos', title: 'Presentamos qué puedes hacer', text: 'Te mostramos qué respalda la muestra, qué conviene cambiar primero y cómo medir si ese cambio funciona.' },
  ] as const;

  let step = $state(0);
  let timelineVisible = $state(false);
  const active = $derived(steps[step]);

</script>

{#if checklist}
<section class="opportunities" aria-labelledby="oportunidades">
  <div class="notebook">
    <h2 id="oportunidades">Ejemplos de qué podemos investigar en {context}</h2>
    {#key context}
      <ul class="checklist" use:whenVisible>
      {#each checklist as item, index (item)}
        <li style:--delay={index * 55 + 'ms'}>
          <svg viewBox="0 0 29 28" width="29" height="28" aria-hidden="true">
            <path d="M23 13v10H4V5h14" fill="none" stroke="#67796e" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" />
            <path class="ink-check" pathLength="1" d="m8 13 6 6L27 4" fill="none" stroke="#17604a" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
          <span>{item}</span>
        </li>
      {/each}
      </ul>
    {/key}
  </div>
</section>
{/if}

<section aria-labelledby="modalidades" class="methods" use:whenVisible>
  <h2 id="modalidades">Tipos de investigación</h2>
  <div class="engagements">
    <article>
      <svg viewBox="0 0 36 36" width="36" height="36" fill="none" aria-hidden="true"><rect x="5" y="7" width="26" height="24" rx="5" stroke="#6ae5c9" stroke-width="2"/><path d="M5 14h26M12 5v5m12-5v5m-12 13 4 4 8-8" stroke="#4ce0e5" stroke-width="2" stroke-linecap="round"/></svg>
      <div><h3>Seguimiento mensual</h3><p>Recibe hallazgos cada mes y mide cómo responden tus clientes a los cambios.</p></div>
    </article>
    <article>
      <svg viewBox="0 0 36 36" width="36" height="36" fill="none" aria-hidden="true"><circle cx="17" cy="19" r="12" stroke="#6ae5c9" stroke-width="2"/><circle cx="17" cy="19" r="6" stroke="#4ce0e5" stroke-width="2"/><path d="M17 19 31 5m-5 0h5v5" stroke="#fce496" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>
      <div><h3>Estudio puntual</h3><p>Investiga una decisión específica, como qué lanzar, qué precio probar o qué servicio mejorar.</p></div>
    </article>
  </div>
</section>

<section aria-labelledby="proceso" class="process" use:whenVisible>
  <h2 id="proceso">Así trabajamos contigo</h2>
  <ol class="timeline" aria-label="Pasos del proceso">
    {#each steps as item, index (item.label)}
      <li>
        <button aria-current={index === step ? 'step' : undefined} aria-controls="detalle-paso" onclick={() => (step = index)}>
          <span>{index + 1}</span>{item.label}
        </button>
      </li>
    {/each}
  </ol>
  <div id="detalle-paso" class="step-card" aria-live="polite" use:whenVisible={() => (timelineVisible = true)}>
    {#key step}
      <div class="step-art">{#if timelineVisible}<BusinessArt kind={active.art} />{/if}</div>
      <div class="step-copy">
        <h3>{active.title}</h3>
        <p>{active.text}</p>
      </div>
    {/key}
  </div>
  <div class="step-controls">
    <button disabled={step === 0} onclick={() => step--}>← Anterior</button>
    <button disabled={step === steps.length - 1} onclick={() => step++}>Siguiente →</button>
  </div>
</section>

<style>
  section { margin-top: clamp(23px, 3.2vw, 39px); }
  .methods { max-width: 960px; margin: clamp(25px, 3.4vw, 42px) auto 0; }
  .process { max-width: 960px; margin: clamp(27px, 4vw, 49px) auto 0; }
  .methods:global([data-visible]), .process:global([data-visible]) { animation: section-in .55s ease-out both; }
  @keyframes section-in { from { opacity: 0; transform: translateY(22px); } }
  h2 { color: var(--text-main); font-size: clamp(1.55rem, 4vw, 2.45rem); line-height: 1.08; margin: 0 0 14px; text-align: center; scroll-margin-top: 18px; }
  h3 { color: var(--accent-mint); font-size: 1.25rem; line-height: 1.12; margin: 0; }
  p { color: var(--text-muted); font-size: 1rem; margin: 5px 0 0; }
  .notebook { position: relative; max-width: 880px; margin: 0 auto; padding: 20px clamp(15px, 5vw, 40px) 20px clamp(35px, 7vw, 65px); color: #243a49; border: 1px solid #bdb89d; border-radius: 5px 16px 16px 5px; background: repeating-linear-gradient(transparent 0 27px, #bccecc 27px 28px), #faf4df; box-shadow: 3px 5px 0 #c6bd9a, 7px 9px 0 #39515e; }
  .notebook::before { content: ''; position: absolute; inset: 0 auto 0 13px; width: 16px; background: radial-gradient(circle at center, var(--bg-main) 0 3.5px, #d3cab0 4px 5px, transparent 5.5px) 0 8px / 16px 28px repeat-y; }
  .notebook::after { content: ''; position: absolute; inset: 0 auto 0 32px; border-left: 1px solid #bd77758c; }
  .notebook h2 { color: #1c4556; margin-bottom: 12px; }
  .checklist { list-style: none; display: grid; grid-template-columns: 1fr 1fr; column-gap: 20px; margin: 0; padding: 0; }
  .checklist li { display: flex; align-items: center; gap: 7px; min-height: 48px; font-size: 1.05rem; line-height: 1.16; }
  .checklist svg { flex: 0 0 29px; }
  .ink-check { stroke-dasharray: 1; }
  .checklist:global([data-visible]) .ink-check { animation: check .48s var(--delay) both; }
  .checklist:global([data-visible]) li > span { animation: section-in .32s var(--delay) both; }
  @keyframes check { from { stroke-dashoffset: 1; } }
  .engagements { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
  .engagements article { display: flex; align-items: flex-start; gap: 10px; border: 1px solid var(--border-subtle); border-radius: 11px; padding: 11px 12px; background: var(--bg-surface); }
  .engagements svg { flex: 0 0 36px; }
  .engagements article > div { flex: 1; }
  .engagements h3, .step-copy h3 { text-align: center; }
  .process { padding-bottom: 0; }
  .timeline { position: relative; display: grid; grid-template-columns: repeat(4, 1fr); margin: 0 0 12px; padding: 0; list-style: none; }
  .timeline::before { content: ''; position: absolute; top: 20px; left: 12.5%; right: 12.5%; border-top: 1px solid var(--border-subtle); }
  .timeline button { position: relative; width: 100%; display: grid; justify-items: center; gap: 3px; color: var(--text-muted); border: 0; background: none; font-size: .95rem; }
  .timeline button span { display: grid; place-items: center; width: 38px; height: 38px; border: 1px solid var(--border-subtle); border-radius: 50%; background: var(--bg-sunken); }
  .timeline button[aria-current] { color: var(--accent-mint); }
  .timeline button[aria-current] span { background: var(--accent-mint); color: var(--bg-sunken); }
  .step-card { display: grid; grid-template-columns: minmax(185px, 41%) 1fr; align-items: center; gap: 14px; min-height: 155px; padding: clamp(12px, 2.5vw, 22px); border: 1px solid var(--border-subtle); border-radius: 14px; background: var(--bg-sunken); }
  .step-art { max-width: 320px; width: 100%; aspect-ratio: 120 / 88; justify-self: center; }
  .step-copy { animation: enter .24s ease-out both; }
  @keyframes enter { from { opacity: 0; transform: translateY(6px); } }
  .step-controls { display: flex; justify-content: space-between; margin-top: 7px; }
  .step-controls button { min-height: 40px; color: var(--accent-cyan); border: 1px solid var(--border-subtle); border-radius: 8px; background: var(--bg-main); padding: 5px 11px; font-size: .95rem; }
  .step-controls button:disabled { opacity: .4; cursor: default; }
  @media (max-width: 480px) {
    .checklist, .engagements { grid-template-columns: 1fr; }
    .checklist li { min-height: 44px; }
    .notebook { padding-left: 39px; }
    .step-card { grid-template-columns: 1fr; gap: 9px; }
    .step-art { max-width: 225px; }
  }
  @media (prefers-reduced-motion: reduce) {
    .methods:global([data-visible]), .process:global([data-visible]), .checklist:global([data-visible]) .ink-check, .checklist:global([data-visible]) li > span, .step-copy { animation: none; }
  }
</style>
