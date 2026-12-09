<script lang="ts">
  import { onMount } from 'svelte';
  import { AuthError, sessionRequest } from '../auth/client';
  import WorkspaceModal from '../auth/WorkspaceModal.svelte';
  import WorkspaceReceipt from '../auth/WorkspaceReceipt.svelte';
  import PageNavigation from '../common/components/PageNavigation.svelte';
  import StudyWizard from './StudyWizard.svelte';
  import type { Detail, Page, Results, Study } from './types';

  let { grants, contextId = '' }: { grants: string[]; contextId?: string } = $props();
  const manager = $derived(grants.includes('ESTUDIO_GESTIONAR'));
  const reporter = $derived(manager || grants.includes('ESTUDIO_RESULTADOS_EMPRESA'));
  const respondent = $derived(grants.includes('ESTUDIO_RESPONDER'));
  const endpoint = '/api/estudios';
  const date = new Intl.DateTimeFormat('es-MX', { dateStyle: 'medium', timeStyle: 'short' });
  const currency = new Intl.NumberFormat('es-MX', { style: 'currency', currency: 'MXN' });
  let listing = $state<Page<Study>>({ items: [], page: 0, totalPages: 0 });
  let creating = $state(false);
  let active = $state<Study>();
  let detail = $state<Detail>();
  let results = $state<Results>();
  let branch = $state('');
  let answers = $state<Record<string, string[]>>({});
  let mode = $state<'results' | 'respond'>('respond');
  let pending = $state<Study>();
  let busy = $state(false);
  let loading = $state(false);
  let issue = $state('');
  let receipt = $state<{ title: string; name: string }>();
  let revision = 0;
  function studyRequest<T>(path: string, method?: string, data?: object) {
    const suffix = contextId ? (path.includes('?') ? '&' : '?') + new URLSearchParams({ contexto: contextId }) : '';
    return sessionRequest<T>(path + suffix, method, data);
  }
  const failure = (e: unknown) => e instanceof AuthError ? e.message : 'No se pudo conectar con la API.';

  async function list(page = 0) {
    loading = true;
    try { listing = await studyRequest<Page<Study>>(endpoint + '?page=' + page); }
    catch (e) { issue = failure(e); }
    finally { loading = false; }
  }

  async function detailFor(sucursal: string) {
    if (!active) return;
    const current = ++revision;
    const root = endpoint + '/' + active.id;
    branch = sucursal;
    detail = results = undefined;
    answers = {};
    loading = true;
    try {
      const params = new URLSearchParams({ sucursal });
      const data = await studyRequest<Detail>(root + '?' + params);
      if (current !== revision) return;
      detail = data;
      if (mode === 'results') await loadResults(0, current);
    } catch (e) { if (current === revision) issue = failure(e); }
    finally { if (current === revision) loading = false; }
  }

  function open(study: Study, nextMode: typeof mode) {
    active = study;
    mode = nextMode;
    const first = study.sucursales[0];
    if (first) void detailFor(first.id);
  }

  function close() {
    revision++;
    active = undefined;
    detail = results = undefined;
    loading = false;
    void list(listing.page);
  }

  async function loadResults(page: number, current = revision) {
    if (!active || !branch) return;
    loading = true;
    try {
      const params = new URLSearchParams({ sucursal: branch, page: String(page) });
      const report = await studyRequest<Results>(endpoint + '/' + active.id + '/resultados?' + params);
      if (current === revision) results = report;
    } catch (e) { if (current === revision) issue = failure(e); }
    finally { if (current === revision) loading = false; }
  }

  function answer(id: string, value: string) { answers[id] = value.trim() ? [value] : []; }
  function multi(id: string, value: string, checked: boolean) {
    const current = answers[id] ?? [];
    answers[id] = checked ? [...current, value] : current.filter((item) => item !== value);
  }

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (busy || !active || !detail) return;
    if (detail.preguntas.some((p) => !answers[p.id]?.length)) { issue = 'Responde todas las preguntas antes de enviar.'; return; }
    busy = true;
    try {
      await studyRequest(endpoint + '/' + active.id + '/respuestas', 'POST', {
        sucursalId: branch, respuestas: detail.preguntas.map((p) => ({ preguntaId: p.id, valores: answers[p.id] })),
      });
      detail.respondido = true;
      receipt = { title: 'Respuesta enviada', name: active.titulo };
    } catch (e) { issue = failure(e); }
    finally { busy = false; }
  }

  function saved(study: Study) {
    creating = false;
    receipt = { title: 'Estudio publicado', name: study.titulo };
    void list();
  }

  async function setStatus() {
    if (!pending || busy) return;
    const row = pending;
    busy = true;
    try {
      await sessionRequest(endpoint + '/' + row.id + '/estado', 'PATCH', { activo: !row.activo });
      pending = undefined;
      receipt = { title: row.activo ? 'Estudio cerrado' : 'Estudio reabierto', name: row.titulo };
      await list(listing.page);
    } catch (e) { pending = undefined; issue = failure(e); }
    finally { busy = false; }
  }

  onMount(() => { void list(); });
</script>

{#if creating}
  <StudyWizard cancel={() => creating = false} {saved} />
{:else if active}
  <section class="studies" aria-labelledby="study-title">
    <button type="button" class="back" disabled={busy} onclick={close}>← Volver a estudios</button>
    <header class="workspace-heading">
      <div><h1 id="study-title">{active.titulo}</h1><p>{active.descripcion}</p></div>
      <label class="branch-label">Sucursal
        <select value={branch} disabled={busy} onchange={(event) => detailFor(event.currentTarget.value)}>
          {#each active.sucursales as row (row.id)}<option value={row.id}>{row.empresa} · {row.sucursal}</option>{/each}
        </select>
      </label>
    </header>
    {#if loading && !results}<p role="status">Cargando estudio…</p>
    {:else if detail && mode === 'respond'}
      {#if detail.respondido}
        <section class="surface answered"><h2>Ya enviaste tus respuestas</h2><p>Gracias por participar en esta sucursal.</p></section>
      {:else if !detail.ficha.activo}
        <p>Este estudio ya está cerrado.</p>
      {:else}
        <form class="workspace-modal-form survey" onsubmit={submit}>
          {#each detail.preguntas as q, index (q.id)}
            <fieldset class="surface question">
              <legend>{index + 1}. {q.texto}</legend>
              {#if q.productoId}<small>{detail.productos.find((p) => p.id === q.productoId)?.nombre}</small>{/if}
              {#if q.formato === 'SELECCION_UNICA' || q.formato === 'SELECCION_MULTIPLE'}
                {#each q.opciones as option (option)}
                  <label class="choice"><input name={q.id} type={q.formato === 'SELECCION_UNICA' ? 'radio' : 'checkbox'}
                    checked={answers[q.id]?.includes(option) ?? false}
                    onchange={(event) => q.formato === 'SELECCION_UNICA' ? answer(q.id, option) : multi(q.id, option, event.currentTarget.checked)} /> {option}</label>
                {/each}
              {:else if q.formato === 'TEXTO'}
                <textarea aria-label={q.texto} rows="3" maxlength="2000" required value={answers[q.id]?.[0] ?? ''} oninput={(event) => answer(q.id, event.currentTarget.value)}></textarea>
              {:else}
                <input aria-label={q.texto} type="number" step={q.formato === 'PRECIO' ? '.01' : '.0001'} min={q.formato === 'PRECIO' ? 0 : undefined}
                  required value={answers[q.id]?.[0] ?? ''} oninput={(event) => answer(q.id, event.currentTarget.value)} />
              {/if}
            </fieldset>
          {/each}
          <footer><button class="admin-primary" disabled={busy}>{busy ? 'Enviando…' : 'Enviar respuestas'}</button></footer>
        </form>
      {/if}
    {:else if detail && results}
      <section class="surface result-heading"><h2>Resultados de la sucursal</h2><strong>{results.total} {results.total === 1 ? 'participación' : 'participaciones'}</strong></section>
      <div class="result-grid">
        {#each detail.preguntas as q (q.id)}
          {@const result = results.preguntas.find((entry) => entry.preguntaId === q.id)}
          {#if result}
            <article class="surface result-card">
              <h3>{q.texto}</h3>
              <small>{detail.productos.find((p) => p.id === q.productoId)?.nombre ?? 'Pregunta general'} · {result.respuestas} respuestas</small>
              {#each Object.entries(result.opciones) as [option, votes] (option)}
                <div class="metric"><span>{option}</span><strong>{votes}</strong>
                  <progress aria-label={option} value={votes} max={Math.max(1, result.respuestas)}></progress>
                </div>
              {/each}
              {#if result.promedio !== null}<p>Promedio <strong>{q.formato === 'PRECIO' ? currency.format(result.promedio) : result.promedio}</strong></p>{/if}
            </article>
          {/if}
        {/each}
      </div>
      {#if results.total}
        <section class="surface response-list" aria-label="Respuestas individuales">
          <h2>Respuestas individuales</h2>
          {#each results.participaciones.items as participation, index (index)}
            <details><summary>Respuesta {results.participaciones.page * 10 + index + 1} · {date.format(new Date(participation.fecha))}</summary>
              <dl>
                {#each participation.respuestas as entry (entry.preguntaId)}
                  <div><dt>{detail.preguntas.find((q) => q.id === entry.preguntaId)?.texto}</dt><dd>{entry.valores.join(' · ')}</dd></div>
                {/each}
              </dl>
            </details>
          {/each}
          <PageNavigation page={results.participaciones.page} totalPages={results.participaciones.totalPages} busy={loading} onpage={loadResults} />
        </section>
      {/if}
    {:else}
      <button class="back" type="button" onclick={() => detailFor(branch)}>Reintentar</button>
    {/if}
  </section>
{:else}
  <section class="studies" aria-labelledby="studies-title">
    <header class="workspace-heading">
      <div><h1 id="studies-title">Estudios de mercado</h1>
        <p>{manager ? 'Publica cuestionarios y consulta resultados por sucursal.' : reporter ? 'Consulta los estudios y las respuestas de tus sucursales.' : 'Elige un estudio disponible para participar.'}</p>
      </div>
      {#if manager}<button class="admin-primary" onclick={() => creating = true}>＋ Nuevo estudio</button>{/if}
    </header>
    {#if loading && !listing.items.length}<p role="status">Cargando estudios…</p>
    {:else if !listing.items.length}<p class="surface">No hay estudios disponibles.</p>{/if}
    <div class="study-list" aria-busy={loading}>
      {#each listing.items as row (row.id)}
        <article class="surface study-row">
          <div><h2>{row.titulo}</h2><p>{row.descripcion}</p></div>
          <div class="study-meta"><span class="admin-pill" class:on={row.activo}>{row.activo ? 'Abierto' : 'Cerrado'}</span><span>{row.sucursales.length} {row.sucursales.length === 1 ? 'sucursal' : 'sucursales'}</span></div>
          <div class="study-actions">
            {#if reporter}<button type="button" onclick={() => open(row, 'results')}>Ver resultados</button>{/if}
            {#if respondent && row.activo}<button class="admin-primary" type="button" onclick={() => open(row, 'respond')}>Contestar</button>{/if}
            {#if manager}<button type="button" onclick={() => pending = row}>{row.activo ? 'Cerrar estudio' : 'Reabrir'}</button>{/if}
          </div>
        </article>
      {/each}
    </div>
    <PageNavigation page={listing.page} totalPages={listing.totalPages} busy={loading} onpage={list} />
  </section>
{/if}

<WorkspaceModal open={!!pending} title={pending?.activo ? 'Cerrar estudio' : 'Reabrir estudio'} {busy} onclose={() => pending = undefined}>
  <div class="workspace-modal-form">
    <p><strong>{pending?.titulo}</strong> {pending?.activo ? 'dejará de recibir respuestas.' : 'volverá a aceptar respuestas.'}</p>
    <footer><button type="button" disabled={busy} onclick={() => pending = undefined}>Cancelar</button>
      <button class="admin-primary" type="button" disabled={busy} onclick={setStatus}>Confirmar</button></footer>
  </div>
</WorkspaceModal>
<WorkspaceModal open={!!issue} title="Revisa la operación" onclose={() => issue = ''}>
  <div class="workspace-modal-form"><p class="admin-feedback failed" role="alert">{issue}</p>
    <footer><button class="admin-primary" type="button" onclick={() => issue = ''}>Entendido</button></footer>
  </div>
</WorkspaceModal>
<WorkspaceReceipt {receipt} onclose={() => receipt = undefined} />

<style>
  .studies, .study-list, .survey, .response-list, .result-card { display: grid; gap: 12px; min-width: 0; }
  .back { justify-self: start; }
  .surface { padding: 15px; border-radius: 12px; border: 1px solid var(--admin-line); background: var(--admin-surface); }
  .study-row { display: grid; grid-template-columns: minmax(0, 1fr) auto; gap: 10px; align-items: start; }
  .study-row h2, .result-heading h2, .response-list h2 { font-size: 1.25rem; margin: 0; }
  .study-row p, .workspace-heading p, dd { overflow-wrap: anywhere; white-space: pre-line; }
  .study-row p { margin: 4px 0 0; }
  .study-meta, .study-actions { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; }
  .study-meta, small { color: var(--admin-muted); }
  .study-actions { grid-column: 1 / -1; }
  .branch-label { display: grid; gap: 5px; min-width: 0; max-width: 100%; }
  .branch-label select { max-width: 100%; }
  .survey fieldset { padding: 12px; }
  .question { display: grid; gap: 8px; }
  .question .choice { display: flex; align-items: center; gap: 7px; }
  .question .choice input { min-height: 0; width: auto; accent-color: var(--admin-accent); }
  .result-heading { display: flex; justify-content: space-between; align-items: center; gap: 8px; flex-wrap: wrap; }
  .result-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 245px), 1fr)); gap: 12px; }
  .result-card h3 { margin: 0; }
  .metric { display: grid; grid-template-columns: minmax(0, 1fr) auto; align-items: center; gap: 4px; }
  progress { grid-column: 1 / -1; width: 100%; accent-color: var(--admin-accent); }
  details { padding: 8px 0; border-bottom: 1px solid var(--admin-line); }
  summary { cursor: pointer; }
  dl { display: grid; gap: 7px; }
  dd { margin: 2px 0 0; color: var(--admin-muted); }
</style>
