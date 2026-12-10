<script lang="ts">
  import { onMount, tick } from 'svelte';
  import { AuthError, sessionRequest } from '../auth/client';
  import WorkspaceModal from '../auth/WorkspaceModal.svelte';
  import PageNavigation from '../common/components/PageNavigation.svelte';
  import StudyPreview from './StudyPreview.svelte';
  import { isChoice, type Branch, type Page, type Product, type QuestionType, type Study } from './types';

  let { cancel, saved }: { cancel: () => void; saved: (study: Study) => void } = $props();
  const labels = ['Alcance', 'Productos y servicios', 'Cuestionario'];
  type Draft = { productoId: string; tipoId: string; texto: string; opciones: string[] };
  const empty = (): Draft => ({ productoId: '', tipoId: '', texto: '', opciones: ['', ''] });
  let step = $state(0);
  let title = $state('');
  let description = $state('');
  let count = $state<number | undefined>(3);
  let picked = $state<Branch[]>([]);
  let selected = $state<string[]>([]);
  let questions = $state<Draft[]>([]);
  let types = $state<QuestionType[]>([]);
  let products = $state<Product[]>([]);
  type Company = { id: string; nombre: string };
  let companies = $state<Page<Company>>({ items: [], page: 0, totalPages: 0 });
  let chosenCompanies = $state<Company[]>([]);
  let companyId = $state('');
  let companyBusy = $state(false);
  let companyRevision = 0;
  let page = $state<Page<Branch>>({ items: [], page: 0, totalPages: 0 });
  let search = $state('');
  let term = $state('');
  let filter = $state('');
  let issue = $state('');
  let busy = $state(false);
  let branchBusy = $state(false);
  let heading = $state<HTMLHeadingElement>();
  let confirm = $state(false);
  let branchRevision = 0;

  const eligible = $derived(products.filter((p) => p.nombre.toLowerCase().includes(filter.trim().toLowerCase())));
  const chosen = $derived(products.filter((p) => selected.includes(p.id)));
  const formatOf = (id: string) => types.find((type) => type.id === id)?.formato;
  const failure = (e: unknown) => e instanceof AuthError ? e.message : 'No se pudo conectar con la API.';

  async function loadCompanies(next = 0) {
    const revision = ++companyRevision;
    companyBusy = true;
    try {
      const result = await sessionRequest<Page<Company>>('/api/estudios/empresas?' + new URLSearchParams({ q: term, page: String(next) }));
      if (revision === companyRevision) companies = result;
    } catch (e) { if (revision === companyRevision) issue = failure(e); }
    finally { if (revision === companyRevision) companyBusy = false; }
  }

  async function focusCompany(id: string) {
    companyId = id;
    page = { items: [], page: 0, totalPages: 0 };
    if (id) await branches();
    else { branchRevision++; branchBusy = false; }
  }

  function toggleCompany(company: Company) {
    if (chosenCompanies.some((c) => c.id === company.id)) {
      chosenCompanies = chosenCompanies.filter((c) => c.id !== company.id);
      picked = picked.filter((row) => row.empresaId !== company.id);
      if (companyId === company.id) void focusCompany(chosenCompanies[0]?.id ?? '');
    } else {
      chosenCompanies = [...chosenCompanies, company];
      void focusCompany(company.id);
    }
  }

  async function branches(next = 0) {
    const revision = ++branchRevision;
    branchBusy = true;
    try {
      const result = await sessionRequest<Page<Branch>>('/api/estudios/sucursales?' + new URLSearchParams({ empresa: companyId, page: String(next) }));
      if (revision === branchRevision) page = result;
    } catch (e) { if (revision === branchRevision) issue = failure(e); }
    finally { if (revision === branchRevision) branchBusy = false; }
  }

  function toggle(row: Branch) {
    picked = picked.some((entry) => entry.id === row.id) ? picked.filter((entry) => entry.id !== row.id) : [...picked, row];
  }

  async function go(next: number) {
    step = next;
    await tick();
    heading?.focus();
  }

  async function next(event: SubmitEvent) {
    event.preventDefault();
    if (busy) return;
    if (step === 0 && (!picked.length || picked.length > 100)) {
      issue = 'Selecciona entre 1 y 100 sucursales.';
      return;
    }
    if (step === 0 && chosenCompanies.some((company) => !picked.some((row) => row.empresaId === company.id))) {
      issue = 'Elegiste empresas sin sucursales. Marca al menos una sucursal en cada empresa seleccionada.';
      return;
    }
    if (step === 1 && (!selected.length || selected.length > 100)) {
      issue = 'Selecciona entre 1 y 100 productos o servicios.';
      return;
    }
    if (step === 2) { confirm = true; return; }
    busy = true;
    try {
      if (step === 0) {
        products = await sessionRequest<Product[]>('/api/estudios/productos', 'POST', { sucursales: picked.map((s) => s.id) });
        selected = selected.filter((id) => products.some((p) => p.id === id));
      } else {
        types = await sessionRequest<QuestionType[]>('/api/estudios/tipos');
        if (!types.length) { issue = 'Activa al menos un tipo de pregunta en Catálogos del sistema.'; return; }
        questions = Array.from({ length: count ?? 0 }, (_, i) => {
          const previous = questions[i];
          if (!previous) return empty();
          if (previous.productoId && !selected.includes(previous.productoId)) return { ...previous, productoId: '' };
          if (!formatOf(previous.tipoId)) return { ...previous, tipoId: '' };
          return previous;
        });
      }
      await go(step + 1);
    } catch (e) { issue = failure(e); }
    finally { busy = false; }
  }

  async function publish() {
    if (busy) return;
    busy = true;
    try {
      const study = await sessionRequest<Study>('/api/estudios', 'POST', {
        titulo: title, descripcion: description, totalPreguntas: count, sucursales: picked.map((s) => s.id),
        productos: selected,
        preguntas: questions.map((p) => ({ ...p, productoId: p.productoId || null,
          opciones: isChoice(formatOf(p.tipoId)) ? p.opciones : [] })),
      });
      saved(study);
    } catch (e) { confirm = false; issue = failure(e); }
    finally { busy = false; }
  }

  onMount(() => { void loadCompanies(); });
</script>

<section class="study-wizard" aria-labelledby="wizard-title">
  <div class="heading">
    <h1 id="wizard-title">Nuevo estudio de mercado</h1>
    <ol class="steps" aria-label="Pasos del estudio">
      {#each labels as label, index (label)}
        <li aria-current={index === step ? 'step' : undefined} class:done={index < step}>
          <span aria-hidden="true">{index < step ? '✓' : index + 1}</span>{label}
        </li>
      {/each}
    </ol>
  </div>

  <div class="study-editor" class:with-preview={step === 2}>
  <form class="workspace-modal-form study-form" onsubmit={next}>
    <h2 tabindex="-1" bind:this={heading}>{labels[step]}</h2>
    {#if step === 0}
      <div class="scope-fields">
        <label><span>Nombre <b class="required-mark">*</b></span><input bind:value={title} required maxlength="160" /></label>
        <label><span>Número de preguntas <b class="required-mark">*</b></span><input type="number" bind:value={count} required min="1" max="50" /></label>
      </div>
      <label><span>¿Qué quieres saber? <b class="required-mark">*</b></span><textarea bind:value={description} required maxlength="2000" rows="3"></textarea></label>
      <div class="scope-fields coverage">
        <section class="selection" aria-labelledby="study-companies">
          <header><h3 id="study-companies">Empresas <b class="required-mark">*</b></h3><span>{chosenCompanies.length} seleccionadas</span></header>
          <div class="study-search">
            <input type="search" bind:value={search} aria-label="Buscar empresa" placeholder="Buscar empresa" maxlength="160"
              onkeydown={(event) => { if (event.key === 'Enter') { event.preventDefault(); term = search.trim(); void loadCompanies(); } }} />
            <button type="button" onclick={() => { term = search.trim(); void loadCompanies(); }}>Buscar</button>
          </div>
          {#if companyBusy}<p role="status">Cargando empresas…</p>
          {:else if !companies.items.length}<p>No hay empresas con sucursales activas en esta búsqueda.</p>
          {:else}
            <div class="selection-list">
              {#each companies.items as company (company.id)}
                <label><input type="checkbox" checked={chosenCompanies.some((c) => c.id === company.id)} onchange={() => toggleCompany(company)} /> {company.nombre}</label>
              {/each}
            </div>
          {/if}
          <PageNavigation page={companies.page} totalPages={companies.totalPages} busy={companyBusy} onpage={loadCompanies} />
        </section>
        <section class="selection" aria-labelledby="study-branches">
          <header><h3 id="study-branches">Sucursales <b class="required-mark">*</b></h3><span>{picked.length} seleccionadas</span></header>
          {#if !chosenCompanies.length}<p>Selecciona una empresa para ver sus sucursales.</p>
          {:else}
            <label>Ver sucursales de
              <select value={companyId} onchange={(event) => focusCompany(event.currentTarget.value)}>
                {#each chosenCompanies as company (company.id)}
                  <option value={company.id}>{company.nombre} ({picked.filter((row) => row.empresaId === company.id).length})</option>
                {/each}
              </select>
            </label>
            {#if branchBusy}<p role="status">Cargando sucursales…</p>
            {:else if !page.items.length}<p>No hay sucursales activas para esta empresa.</p>
            {:else}
              <div class="selection-list">
                {#each page.items as row (row.id)}
                  <label><input type="checkbox" checked={picked.some((s) => s.id === row.id)} onchange={() => toggle(row)} /> {row.sucursal}</label>
                {/each}
              </div>
            {/if}
            <PageNavigation page={page.page} totalPages={page.totalPages} busy={branchBusy} onpage={branches} />
          {/if}
        </section>
      </div>
      {#if picked.length}
        <div class="picked" aria-label="Sucursales seleccionadas">
          {#each picked as row (row.id)}
            <button type="button" aria-label={'Quitar ' + row.empresa + ' · ' + row.sucursal} onclick={() => toggle(row)}>{row.empresa} · {row.sucursal} ×</button>
          {/each}
        </div>
      {/if}
    {:else if step === 1}
      <div class="selection">
        <header><h3>Catálogo disponible <b class="required-mark">*</b></h3><span>{selected.length} seleccionados</span></header>
        <label>Filtrar catálogo <input type="search" bind:value={filter} /></label>
        {#if eligible.length}
          <div class="product-list">
            {#each eligible as product (product.id)}
              <label><input type="checkbox" checked={selected.includes(product.id)}
                onchange={(event) => selected = event.currentTarget.checked ? [...selected, product.id] : selected.filter((id) => id !== product.id)} />
                <span><strong>{product.nombre}</strong><small>{product.sucursales.length} de {picked.length} sucursales</small></span>
              </label>
            {/each}
          </div>
        {:else}<p>No hay productos o servicios disponibles con esta selección.</p>{/if}
      </div>
    {:else}
      <p>Las preguntas vinculadas a un producto solo aparecen en las sucursales donde se maneja.</p>
      {#each questions as question, index (index)}
        <fieldset class="question-card">
          <legend>Pregunta {index + 1} de {count}</legend>
          <label><span>Pregunta <b class="required-mark">*</b></span><input bind:value={question.texto} required maxlength="500" /></label>
          <div class="question-fields">
            <label>Producto o servicio
              <select bind:value={question.productoId}>
                <option value="">General para todas las sucursales</option>
                {#each chosen as product (product.id)}<option value={product.id}>{product.nombre}</option>{/each}
              </select>
            </label>
            <label><span>Tipo de pregunta <b class="required-mark">*</b></span>
              <select bind:value={question.tipoId} required>
                <option value="" disabled>Selecciona el tipo</option>
                {#each types as type (type.id)}<option value={type.id}>{type.nombre}</option>{/each}
              </select>
            </label>
          </div>
          {#if isChoice(formatOf(question.tipoId))}
            <div class="option-list">
              {#each question.opciones as _, position (position)}
                <label>Opción {position + 1}
                  <input bind:value={question.opciones[position]} required maxlength="160" />
                </label>
                {#if question.opciones.length > 2}
                  <button type="button" aria-label={'Quitar opción ' + (position + 1)} onclick={() => question.opciones.splice(position, 1)}>×</button>
                {/if}
              {/each}
            </div>
            <button type="button" disabled={question.opciones.length >= 20} onclick={() => question.opciones.push('')}>＋ Agregar opción</button>
          {/if}
        </fieldset>
      {/each}
    {/if}
    <footer>
      <button type="button" disabled={busy} onclick={() => step ? go(step - 1) : cancel()}>{step ? '← Atrás' : 'Cancelar'}</button>
      <button class="admin-primary" disabled={busy || branchBusy}>{step === 2 ? 'Revisar publicación' : 'Siguiente →'}</button>
    </footer>
  </form>
  {#if step === 2}<StudyPreview {title} {description} branches={picked} products={chosen} {types} {questions} />{/if}
  </div>
</section>

<WorkspaceModal open={confirm} title="Publicar estudio" busy={busy} onclose={() => confirm = false}>
  <div class="workspace-modal-form">
    <p><strong>{title}</strong></p>
    <p>{picked.length} sucursales · {selected.length} productos o servicios · {questions.length} preguntas</p>
    <footer><button type="button" disabled={busy} onclick={() => confirm = false}>Revisar</button>
      <button class="admin-primary" type="button" disabled={busy} onclick={publish}>{busy ? 'Publicando…' : 'Publicar'}</button></footer>
  </div>
</WorkspaceModal>

<WorkspaceModal open={!!issue} title="Revisa el estudio" onclose={() => issue = ''}>
  <div class="workspace-modal-form"><p role="alert" class="admin-feedback failed">{issue}</p>
    <footer><button type="button" class="admin-primary" onclick={() => issue = ''}>Entendido</button></footer>
  </div>
</WorkspaceModal>

<style>
  .study-wizard, .heading, .selection, .question-card { display: grid; gap: 14px; }
  .heading h1 { font-size: clamp(1.8rem, 3vw, 2.65rem); }
  .steps { position: relative; isolation: isolate; list-style: none; padding: 0; display: grid; grid-template-columns: repeat(3, 1fr); width: min(100%, 34rem); margin: 0 auto; }
  .steps::before { content: ''; position: absolute; top: 17px; left: 16.66%; right: 16.66%; height: 2px; background: var(--admin-line); z-index: -1; }
  .steps li { display: grid; justify-items: center; gap: 5px; text-align: center; color: var(--admin-muted); }
  .steps li span { display: grid; place-items: center; width: 36px; height: 36px; border-radius: 50%; border: 1px solid var(--admin-line); background: var(--admin-surface); }
  .steps [aria-current] { color: var(--admin-accent); font-weight: 700; }
  .steps [aria-current] span { background: var(--admin-button); color: var(--admin-on-button); }
  .steps .done span { background: var(--admin-selected); color: var(--admin-accent); }
  .study-form { padding: clamp(12px, 3vw, 26px); background: var(--admin-surface); border: 1px solid var(--admin-line); border-radius: 14px; }
  .study-editor { display: grid; gap: 14px; min-width: 0; }
  .study-wizard { container-type: inline-size; }
  @container (min-width: 700px) { .study-editor.with-preview { grid-template-columns: minmax(0, 1.45fr) minmax(250px, 1fr); } }
  .scope-fields, .question-fields, .selection-list, .product-list { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
  .selection header { display: flex; flex-wrap: wrap; justify-content: space-between; gap: 8px; align-items: center; }
  .study-search { display: flex; gap: 6px; }
  .study-search input { flex: 1; min-width: 0; }
  .selection header span, .product-list small { color: var(--admin-muted); }
  .question-card { padding: 12px; }
  .coverage { align-items: start; }
  .coverage .selection { padding: 12px; border: 1px solid var(--admin-line); border-radius: 10px; }
  .selection-list { grid-template-columns: 1fr; gap: 2px; }
  .selection-list label, .product-list label { display: flex; align-items: center; gap: 9px; padding: 6px; }
  .selection-list input, .product-list input { width: auto; min-height: auto; accent-color: var(--admin-accent); }
  .product-list { max-height: 390px; overflow: auto; }
  .product-list label { border: 1px solid var(--admin-line); border-radius: 9px; }
  .product-list label:has(input:checked) { background: var(--admin-selected); }
  .product-list small { display: block; }
  .picked { display: flex; flex-wrap: wrap; gap: 6px; }
  .picked button { background: var(--admin-selected); }
  .option-list { display: grid; grid-template-columns: minmax(0, 1fr) auto; gap: 6px; align-items: end; }
  .option-list label { grid-column: 1; }
  .question-card > button { justify-self: start; }
  @media (width < 600px) { .scope-fields, .question-fields, .selection-list, .product-list { grid-template-columns: 1fr; } }
</style>
