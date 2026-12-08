<script lang="ts">
  import { onMount, tick } from 'svelte';
  import { AuthError, sessionRequest } from '../auth/client';
  import WorkspaceModal from '../auth/WorkspaceModal.svelte';
  import WorkspaceIcon from '../auth/WorkspaceIcon.svelte';
  import WorkspaceSearch from '../auth/WorkspaceSearch.svelte';
  import WorkspaceTable from '../common/components/WorkspaceTable.svelte';
  import DirectoryTable from '../common/components/DirectoryTable.svelte';
  import PageNavigation from '../common/components/PageNavigation.svelte';
  import Spinner from '../common/components/BichoSpinner.svelte';
  import ArticuloArt from './ArticuloArt.svelte';
  import SeleccionEmpresas from './SeleccionEmpresas.svelte';
  import CoberturaSucursales from './CoberturaSucursales.svelte';
  import TagsField from './TagsField.svelte';
  import EmpresaPicker from './EmpresaPicker.svelte';
  import { moneda, fecha, etiquetas, coberturaPayload, type BranchDraft, type Empresa, type Sucursal, type Articulo, type Asignacion, type Alcance, type Pagina, type Precio, type Tipo } from './catalogo';
  import './catalogo.css';

  const base = '/api/catalogo';
  type Tab = 'catalogo' | 'asignaciones' | 'etiquetas';
  type AsignacionDraft = { empresaId: string; empresa: string; precio?: number; tags: string; sucursales: BranchDraft[]; loading?: boolean };
  let tab = $state<Tab>('catalogo');
  let alcance = $state<Alcance>();
  let contextId = $state('');
  let result = $state<Pagina<Articulo>>({ items: [], page: 0, totalPages: 0 });
  let loading = $state(true);
  let saving = $state(false);
  let error = $state('');
  let notice = $state('');
  let formError = $state('');
  let draft = $state('');
  let query = $state('');
  let tipo = $state<'' | Tipo>('');
  let tagFilter = $state('');
  let tagDraft = $state('');
  let tagCompanyFilter = $state('');
  let tagCompany = $state('');
  let tagCompanyDraft = $state('');
  let tagBranchDraft = $state('');
  let tagBranch = $state('');
  let tagBranchFilter = $state('');
  let tagBranchOptions = $state<Sucursal[]>([]);
  let tagOptionVersion = 0;
  let tagSearch = $state('');
  let tagResults = $state<{ nombre: string; registros: number }[]>([]);
  let tagLoading = $state(false);
  let tagError = $state('');
  let tagVersion = 0;
  let creating = $state(false);
  let createStep = $state<1 | 2>(1);
  let assignMode = $state<'' | 'ahora' | 'despues'>('');
  let stepTitle = $state<HTMLElement>();
  let defaults: { price?: number; tags: string } | undefined;
  let editing = $state<Articulo>();
  let item = $state<Articulo>();
  let version = 0;
  let assignments = $state<Asignacion[]>([]);
  let assignmentBusy = $state(false);
  let assignmentError = $state('');
  let assignment = $state<Asignacion>();
  let assignmentEditor = $state(false);
  let empresaId = $state('');
  let assignmentPrice = $state<number>();
  let assignmentTags = $state('');
  let ownAssignmentPrice = $state(false);
  let ownAssignmentTags = $state(false);
  let name = $state('');
  let formType = $state<Tipo>('PRODUCTO');
  let description = $state('');
  let price = $state<number>();
  let tags = $state('');
  let upload = $state('');
  let preview = $state('');
  let fileName = $state('');
  let fileInput = $state<HTMLInputElement>();
  let removing = $state(false);
  let reading = $state(false);
  let pendingAssignments = $state<AsignacionDraft[]>([]);
  let bulkAssigning = $state(false);
  let companyCoverage = $state<BranchDraft[]>([]);
  let coverageBusy = $state(false);
  const scopedBranch = $derived(alcance?.sucursal ?? null);
  let history = $state<{ item: Articulo; assignment?: Asignacion; branch?: { id: string; name: string } }>();
  let prices = $state<Pagina<Precio>>({ items: [], page: 0, totalPages: 0 });
  let historyBusy = $state(false);
  let historyError = $state('');
  let status = $state<{ item: Articulo; assignment?: Asignacion }>();
  let editor = $state<HTMLElement>();
  let details = $state<Articulo>();
  const manager = $derived(alcance?.general ?? false);
  const canWrite = $derived(manager || (!!alcance?.empresa?.activa && (!scopedBranch || scopedBranch.activa)));

  function scopedRequest<T>(path: string, method?: string, data?: object) {
    const selected = contextId ? (path.includes('?') ? '&' : '?') + new URLSearchParams({ contexto: contextId }) : '';
    return sessionRequest<T>(path + selected, method, data);
  }

  async function switchContext(id: string) {
    if (saving || loading || reading || id === contextId) return;
    ++version;
    ++tagVersion;
    contextId = id;
    alcance = undefined;
    item = undefined;
    editing = undefined;
    assignmentEditor = false;
    tab = 'catalogo';
    draft = '';
    tagDraft = '';
    await load(0, '', '', '', '', '');
  }

  function failure(e: unknown) {
    return e instanceof AuthError ? e.message : 'No se pudo completar la solicitud.';
  }

  async function load(page = 0, term = query, type = tipo, tag = tagFilter, companyFilter = tagCompanyFilter, branchFilter = tagBranchFilter) {
    loading = true;
    error = '';
    try {
      alcance ??= await scopedRequest<Alcance>(base + '/alcance');
      contextId = alcance.contexto ?? '';
      const params = new URLSearchParams({ page: String(page), nombre: term, etiqueta: tag });
      if (branchFilter) params.set('sucursalEtiqueta', branchFilter);
      if (companyFilter) params.set('empresaEtiqueta', companyFilter);
      if (type) params.set('tipo', type);
      result = await scopedRequest<Pagina<Articulo>>(base + '?' + params);
      query = term;
      tipo = type;
      tagFilter = tag;
      tagCompanyFilter = companyFilter;
      tagBranchFilter = branchFilter;
    } catch (e) { error = failure(e); }
    finally { loading = false; }
  }

  async function loadTags(term = '', company = tagCompany, branch = tagBranch) {
    const current = ++tagVersion;
    tagLoading = true;
    tagError = '';
    tagResults = [];
    tagCompany = company;
    tagBranch = branch;
    try {
      const params = new URLSearchParams({ nombre: term });
      if (branch) params.set('sucursalId', branch);
      if (company) params.set('empresaId', company);
      const entries = await scopedRequest<typeof tagResults>(base + '/etiquetas?' + params);
      if (current === tagVersion) tagResults = entries;
    } catch (e) { if (current === tagVersion) tagError = failure(e); }
    finally { if (current === tagVersion) tagLoading = false; }
  }

  function showTagged(tag: string) {
    draft = '';
    tagDraft = tag;
    tab = 'catalogo';
    void load(0, '', '', tag, tagCompany, tagBranch);
  }

  $effect(() => {
    const company = tagCompanyDraft;
    const token = ++tagOptionVersion;
    tagBranchDraft = '';
    tagBranchOptions = [];
    if (!company) return;
    void scopedRequest<Sucursal[]>(base + '/empresas/' + company + '/sucursales').then((options) => {
      if (token === tagOptionVersion) tagBranchOptions = options;
    }).catch((e: unknown) => { if (token === tagOptionVersion) tagError = failure(e); });
  });

  function resetForm() {
    formError = '';
    upload = '';
    preview = '';
    fileName = '';
    removing = false;
  }

  function seleccion(company: Empresa, checked: boolean) {
    if (!checked) {
      pendingAssignments = pendingAssignments.filter((row) => row.empresaId !== company.id);
      return;
    }
    if (pendingAssignments.length >= 50) {
      formError = 'Puedes asignar hasta 50 empresas por operación.';
      return;
    }
    pendingAssignments = [...pendingAssignments, { empresaId: company.id, empresa: company.nombre,
      precio: creating ? price : item?.precio, tags: creating ? tags : item?.etiquetas.join(', ') ?? '', sucursales: [], loading: true }];
  }

  function batchPayload() {
    return pendingAssignments.map((row) => ({
      empresaId: row.empresaId, precio: row.precio, etiquetas: etiquetas(row.tags), sucursales: coberturaPayload(row.sucursales),
    }));
  }

  function saveBatch(event: SubmitEvent) {
    event.preventDefault();
    if (!item || !pendingAssignments.length || pendingAssignments.some((row) => row.loading)) return;
    const row = item;
    void mutate(async () => {
      await scopedRequest(base + '/' + row.id + '/asignaciones/lote', 'PUT', { empresas: batchPayload() });
      bulkAssigning = false;
      notice = 'Asignaciones guardadas';
      await openAssignments(row);
    });
  }

  function startCreate() {
    if (reading) return;
    resetForm();
    editing = undefined;
    name = '';
    formType = 'PRODUCTO';
    description = '';
    price = undefined;
    tags = '';
    pendingAssignments = [];
    companyCoverage = [];
    coverageBusy = false;
    createStep = 1;
    assignMode = '';
    defaults = undefined;
    creating = true;
  }

  async function startEdit(row: Articulo) {
    if (reading) return;
    resetForm();
    editing = row;
    name = row.nombre;
    formType = row.tipo;
    description = row.descripcion;
    price = row.precio;
    tags = row.etiquetas.join(', ');
    await tick();
    editor?.querySelector<HTMLElement>('h2')?.focus();
  }

  async function readImage(event: Event) {
    const input = event.currentTarget as HTMLInputElement;
    const file = input.files?.[0];
    if (!file || reading) return;
    formError = '';
    if (!['image/png', 'image/jpeg'].includes(file.type) || file.size > 2 * 1024 * 1024) {
      formError = 'Selecciona una imagen PNG o JPG de hasta 2 MB.';
      input.value = '';
      return;
    }
    reading = true;
    try {
      preview = await new Promise<string>((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => typeof reader.result === 'string' ? resolve(reader.result) : reject();
        reader.onerror = reject;
        reader.readAsDataURL(file);
      });
      upload = preview.split(',')[1];
      fileName = file.name;
      removing = false;
    } catch { formError = 'No se pudo leer la imagen.'; }
    finally { reading = false; }
  }

  async function mutate(operation: () => Promise<void>) {
    if (saving) return;
    saving = true;
    formError = '';
    notice = '';
    try { await operation(); }
    catch (e) { formError = failure(e); }
    finally { saving = false; }
  }

  async function goToStep(step: 1 | 2) {
    formError = '';
    createStep = step;
    await tick();
    stepTitle?.focus();
  }

  function nextStep(event: SubmitEvent) {
    event.preventDefault();
    if (reading || price === undefined) return;
    if (!name.trim() || !description.trim()) { formError = 'Completa el nombre y la descripción.'; return; }
    if (!validTags(etiquetas(tags))) return;
    if (defaults) for (const row of pendingAssignments) {
      if (row.precio === defaults.price) row.precio = price;
      if (row.tags === defaults.tags) row.tags = tags;
    }
    defaults = { price, tags };
    void goToStep(2);
  }

  function saveArticulo(event: SubmitEvent) {
    event.preventDefault();
    const assignNow = creating && assignMode === 'ahora';
    if (reading || price === undefined || (assignNow && (coverageBusy || pendingAssignments.some((row) => row.loading)))) return;
    if (creating && !assignMode) { formError = 'Indica cuándo quieres asignar el registro.'; return; }
    if (assignNow && !scopedBranch) {
      const complete = manager ? pendingAssignments.length > 0 && pendingAssignments.every((row) => row.sucursales.some((branch) => branch.activa && branch.available))
        : companyCoverage.some((branch) => branch.activa && branch.available);
      if (!complete) { formError = 'Elige al menos una sucursal activa en cada empresa antes de registrar.'; return; }
    }
    const current = editing;
    const body = {
      nombre: name.trim(), tipo: formType, descripcion: description.trim(), precio: price,
      etiquetas: etiquetas(tags), imagen: upload || null, quitarImagen: removing,
      asignarDespues: creating && assignMode === 'despues',
      asignaciones: assignNow && manager ? batchPayload() : [],
      sucursales: assignNow && !manager && !scopedBranch ? coberturaPayload(companyCoverage) : null,
    };
    if (!body.nombre || !body.descripcion) { formError = 'Completa el nombre y la descripción.'; return; }
    if (!validTags(body.etiquetas) || body.asignaciones.some((row) => !validTags(row.etiquetas))) return;
    void mutate(async () => {
      const row = await scopedRequest<Articulo>(current ? base + '/' + current.id : base, current ? 'PUT' : 'POST', body);
      creating = false;
      editing = undefined;
      notice = current ? 'Cambios guardados en ' + row.nombre : 'Registraste ' + row.nombre;
      await load(current ? result.page : 0);
    });
  }

  async function openAssignments(row: Articulo) {
    editing = undefined;
    const current = ++version;
    tab = 'asignaciones';
    item = row;
    assignments = [];
    assignmentError = '';
    assignmentBusy = true;
    try {
      const rows = await scopedRequest<Asignacion[]>(base + '/' + row.id + '/asignaciones');
      if (current === version) assignments = rows;
    } catch (e) {
      if (current === version) assignmentError = failure(e);
    } finally {
      if (current === version) assignmentBusy = false;
    }
  }

  function startAssignment(row?: Asignacion) {
    if (!item) return;
    assignment = row;
    empresaId = row?.empresaId ?? alcance?.empresa?.id ?? '';
    const branch = scopedBranch ? row?.sucursales[0] : undefined;
    ownAssignmentPrice = branch?.precioPropio ?? false;
    ownAssignmentTags = branch?.etiquetasPropias ?? false;
    assignmentPrice = row?.precio ?? item.precio;
    assignmentTags = (row?.etiquetas ?? item.etiquetas).join(', ');
    companyCoverage = [];
    coverageBusy = false;
    formError = '';
    assignmentEditor = true;
  }

  function validTags(values: string[]) {
    if (values.length <= 20 && values.every((tag) => tag.length <= 48)) return true;
    formError = 'Usa hasta 20 etiquetas de máximo 48 caracteres cada una.';
    return false;
  }

  function saveAssignment(event: SubmitEvent) {
    event.preventDefault();
    if (!item || !empresaId || ((!scopedBranch || ownAssignmentPrice) && assignmentPrice === undefined) || coverageBusy) return;
    const localTags = etiquetas(assignmentTags);
    if (!validTags(localTags)) return;
    const current = item;
    void mutate(async () => {
      const path = base + '/' + current.id + '/asignaciones';
      if (scopedBranch) {
        await scopedRequest(path + '/' + empresaId + '/sucursal', 'PUT',
          { sucursalId: scopedBranch.id, activa: assignment?.sucursales[0]?.activa ?? true, precio: ownAssignmentPrice ? assignmentPrice : null, etiquetas: ownAssignmentTags ? localTags : null });
      } else {
        await scopedRequest(path, 'PUT', { empresaId, precio: assignmentPrice, etiquetas: localTags, sucursales: coberturaPayload(companyCoverage) });
      }
      assignmentEditor = false;
      notice = 'Asignación guardada';
      await openAssignments(current);
    });
  }

  function confirmStatus(row: Articulo, local?: Asignacion) {
    formError = '';
    status = { item: row, assignment: local };
  }

  function saveStatus() {
    if (!status) return;
    const { item: row, assignment: local } = status;
    void mutate(async () => {
      const path = base + '/' + row.id + (local ? '/asignaciones/' + local.empresaId : '');
      const branch = scopedBranch && local?.sucursales[0];
      if (branch) await scopedRequest(path + '/sucursal', 'PUT', { sucursalId: branch.sucursalId, activa: !branch.activa,
        precio: branch.precioPropio ? branch.precio : null, etiquetas: branch.etiquetasPropias ? branch.etiquetas : null });
      else await scopedRequest(path + '/estado', 'PATCH', { activo: !(local?.activa ?? row.activo) });
      status = undefined;
      notice = 'Estado actualizado';
      if (local) await openAssignments(row);
      else await load(result.page);
    });
  }

  async function openHistory(row: Articulo, local?: Asignacion, page = 0, branch?: { id: string; name: string }) {
    history = { item: row, assignment: local, branch };
    historyBusy = true;
    historyError = '';
    try {
      const params = new URLSearchParams({ page: String(page) });
      if (local) params.set('empresaId', local.empresaId);
      if (branch) params.set('sucursalId', branch.id);
      prices = await scopedRequest<Pagina<Precio>>(base + '/' + row.id + '/precios?' + params);
    } catch (e) { historyError = failure(e); }
    finally { historyBusy = false; }
  }

  onMount(() => { void load(); });
</script>

<section class="catalog-module" aria-labelledby="catalog-title">
  {#if creating || bulkAssigning}
    <header class="workspace-heading catalog-heading"><div class="catalog-flow-heading">
      <button type="button" disabled={saving || reading} onclick={() => { creating = false; bulkAssigning = false; }}>← {creating ? 'Catálogo' : 'Asignaciones'}</button>
      <h1 id="catalog-title">{creating ? 'Nuevo producto o servicio' : 'Asignar empresas'}</h1>
      {#if bulkAssigning && item}<p>{item.nombre}</p>{/if}
    </div></header>
    {#if creating}
      <ol class="catalog-steps" class:advanced={createStep === 2} aria-label="Pasos del registro">
        <li class:current={createStep === 1} aria-current={createStep === 1 ? 'step' : undefined}><span aria-hidden="true">{createStep === 2 ? '✓' : '1'}</span> Datos generales</li>
        <li class:current={createStep === 2} aria-current={createStep === 2 ? 'step' : undefined}><span aria-hidden="true">2</span> Asignación a sucursales</li>
      </ol>
      {#if createStep === 1}
        <form class="workspace-modal-form catalog-form catalog-step-form" onsubmit={nextStep}>
          <h2 tabindex="-1" bind:this={stepTitle}>Datos generales</h2>
          {@render articuloFields()}
          <footer><button type="button" disabled={reading} onclick={() => creating = false}>Cancelar</button>
          <button class="admin-primary" disabled={reading}>Siguiente →</button></footer>
        </form>
      {:else}
        <form class="workspace-modal-form catalog-form catalog-step-form" onsubmit={saveArticulo}>
          <h2 tabindex="-1" bind:this={stepTitle}>Asignación a sucursales</h2>
          <div class="catalog-step-summary"><strong>{name}</strong><span>{price === undefined ? '' : moneda.format(price)} MXN</span></div>
          {#if formError}<p role="alert" class="admin-feedback failed">{formError}</p>{/if}
          <fieldset class="catalog-choice">
            <legend>¿Cuándo quieres asignarlo a sucursales? <span class="required-mark" aria-hidden="true">*</span></legend>
            <label><input type="radio" bind:group={assignMode} value="ahora" required /> <span>Asignar ahora <small>Elige a qué sucursales llegará.</small></span></label>
            <label><input type="radio" bind:group={assignMode} value="despues" /> <span>Asignar después <small>Guárdalo en el catálogo y configura las sucursales más adelante.</small></span></label>
          </fieldset>
          {#if assignMode === 'ahora'}
            {#if manager}
              {@render tableAssignments([])}
            {:else if alcance?.empresa && !scopedBranch}
              <section class="catalog-optional" aria-label="Sucursales">
                <h2>Sucursales de {alcance.empresa.nombre}</h2>
                <CoberturaSucursales empresaId={alcance.empresa.id} companyPrice={price} companyTags={tags} context={contextId || undefined} bind:values={companyCoverage} onbusy={(value) => coverageBusy = value} />
              </section>
            {:else if scopedBranch}
              <p>Sucursal asignada: {scopedBranch.nombre}</p>
            {/if}
          {/if}
          <footer><button type="button" disabled={saving} onclick={() => goToStep(1)}>← Atrás</button>
          <button class="admin-primary" disabled={saving || (assignMode === 'ahora' && (coverageBusy || pendingAssignments.some((row) => row.loading)))}>{saving ? 'Guardando…' : 'Registrar'}</button></footer>
        </form>
      {/if}
    {:else}
      <form class="workspace-modal-form catalog-form catalog-bulk-form" onsubmit={saveBatch}>
        {#if formError}<p class="admin-feedback failed" role="alert">{formError}</p>{/if}
        {@render tableAssignments(assignments.map((row) => row.empresaId))}
        <footer><button type="button" disabled={saving} onclick={() => bulkAssigning = false}>Cancelar</button>
        <button class="admin-primary" disabled={saving || !pendingAssignments.length || pendingAssignments.some((row) => row.loading)}>Guardar asignaciones</button></footer>
      </form>
    {/if}
  {:else}
  <header class="workspace-heading catalog-heading">
    <div><h1 id="catalog-title">Productos y servicios</h1>
      {#if alcance?.empresa}<p>{alcance.empresa.nombre}{scopedBranch ? ' · ' + scopedBranch.nombre : ''}</p>{/if}
    </div>
    <div class="catalog-inline">
      {#if alcance && !manager && alcance.contextos.length > 1}
        <label class="catalog-context">Administrar <select value={alcance.contexto ?? ''} disabled={loading || saving} onchange={(event) => switchContext(event.currentTarget.value)}>
          {#each alcance.contextos as option (option.id)}<option value={option.id}>{option.empresa.nombre}{option.sucursal ? ' · ' + option.sucursal.nombre : ' · Toda la empresa'}</option>{/each}
        </select></label>
      {/if}
      <button class="admin-primary" disabled={!canWrite || saving} onclick={startCreate}><span aria-hidden="true">＋</span> Nuevo registro</button>
    </div>
  </header>

  <nav class="admin-tabs" aria-label="Productos y servicios">
    <button aria-current={tab === 'catalogo' ? 'page' : undefined} disabled={saving || reading} onclick={() => { tab = 'catalogo'; item = undefined; assignmentEditor = false; }}>Catálogo</button>
    <button aria-current={tab === 'asignaciones' ? 'page' : undefined} disabled={saving || reading} onclick={() => { tab = 'asignaciones'; editing = undefined; }}>Asignaciones</button>
    <button aria-current={tab === 'etiquetas' ? 'page' : undefined} disabled={saving || reading} onclick={() => { assignmentEditor = false; tab = 'etiquetas'; editing = undefined; tagSearch = ''; void loadTags('', '', ''); }}>Etiquetas</button>
  </nav>

  {#if alcance && !manager && !canWrite}<p class="admin-feedback">Puedes consultar el catálogo. Para registrar o asignar, tu cuenta debe estar vinculada a una empresa activa.</p>{/if}
  {#if notice}<p class="admin-feedback" role="status">{notice}</p>{/if}
  {#if error}<div class="catalog-inline"><p class="admin-feedback failed" role="alert">{error}</p><button onclick={() => load(0)}>Reintentar</button></div>{/if}

  {#if tab === 'etiquetas'}
    <section class="catalog-tag-directory" aria-label="Directorio de etiquetas">
      <div class="catalog-inline">
        <button aria-pressed={!tagCompany} onclick={() => loadTags(tagSearch, '', '')}>Generales</button>
        {#if !manager && !scopedBranch && alcance?.empresa?.activa}<button aria-pressed={tagCompany === alcance.empresa.id} onclick={() => loadTags(tagSearch, alcance?.empresa?.id, '')}>Mi empresa</button>{/if}
        {#if scopedBranch?.activa}<button aria-pressed={tagBranch === scopedBranch.id} onclick={() => loadTags(tagSearch, scopedBranch.empresaId, scopedBranch.id)}>Mi sucursal</button>{/if}
      </div>
      {#if manager}
        <form class="catalog-tag-company" onsubmit={(event) => { event.preventDefault(); void loadTags(tagSearch, tagCompanyDraft, tagBranchDraft); }}>
          <EmpresaPicker bind:value={tagCompanyDraft} />
          {#if tagCompanyDraft}<label>Nivel <select bind:value={tagBranchDraft}><option value="">Toda la empresa</option>
            {#each tagBranchOptions.filter((branch) => branch.activa) as branch (branch.id)}<option value={branch.id}>{branch.nombre}</option>{/each}
          </select></label>{/if}
          <button class="admin-primary" disabled={!tagCompanyDraft || tagLoading}>Ver etiquetas de la empresa</button>
        </form>
      {/if}
      <WorkspaceSearch bind:value={tagSearch} label="Buscar etiquetas" busy={tagLoading} onsearch={(term) => void loadTags(term)} />
      {#if tagLoading}<Spinner size={42} mensaje="Cargando etiquetas…" />
      {:else if tagError}<p class="admin-feedback failed" role="alert">{tagError}</p>
      {:else if tagResults.length}
        <ul>{#each tagResults as tag (tag.nombre)}<li><button onclick={() => showTagged(tag.nombre)}><strong>{tag.nombre}</strong><small>{tag.registros} {tag.registros === 1 ? 'registro' : 'registros'}</small></button></li>{/each}</ul>
      {:else}<p>No hay etiquetas para mostrar.</p>{/if}
    </section>
  {:else if tab === 'catalogo' || !item}
    <div class="catalog-split" class:editing={!!editing}>
      <div class="catalog-list">
        <div class="catalog-controls">
          <WorkspaceSearch bind:value={draft} label="Buscar por nombre" maxLength={160} busy={loading} onsearch={(term) => void load(0, term)} />
          <label>Tipo <select value={tipo} disabled={loading} onchange={(event) => load(0, query, event.currentTarget.value as '' | Tipo)}>
            <option value="">Todos</option><option value="PRODUCTO">Productos</option><option value="SERVICIO">Servicios</option>
          </select></label>
          <form class="catalog-filter" onsubmit={(event) => { event.preventDefault(); void load(0, query, tipo, tagDraft.trim()); }}>
            <label>{tagBranchFilter ? 'Etiqueta de sucursal' : tagCompanyFilter ? 'Etiqueta de empresa' : 'Etiqueta general'} <input type="search" bind:value={tagDraft} maxlength="48" placeholder="Ej. refrescos" /></label>
            <button disabled={loading}>Aplicar</button>
          </form>
        </div>
        {#if tagCompanyFilter}<button onclick={() => { tagDraft = ''; void load(0, query, tipo, '', '', ''); }}>Quitar filtro de empresa</button>{/if}
        {#if tab === 'asignaciones'}<p class="catalog-hint">Elige un registro para ver sus asignaciones.</p>{/if}
        {#if loading}<Spinner size={48} mensaje="Cargando catálogo…" />
        {:else if result.items.length}
          <DirectoryTable label="Catálogo de productos y servicios" rows={result.items} key={(row) => row.id} selected={editing?.id}
            columns={[{ label: 'Producto o servicio' }, { label: 'Precio base', size: 'state' }, { label: 'Acciones', size: 'action' }]}>
            {#snippet cells(row)}
              <th scope="row">
                <div class="catalog-identity"><ArticuloArt item={row} /><div><button class="catalog-name" type="button" onclick={() => details = row}>{row.nombre}</button>
                  <small>{row.tipo === 'PRODUCTO' ? 'Producto' : 'Servicio'}{row.activo ? '' : ' · Inactivo'}</small>
                  {#if row.etiquetas.length}<div class="catalog-tags">
                    {#each row.etiquetas.slice(0, 3) as tag (tag)}
                      <button type="button" onclick={() => { tagDraft = tag; void load(0, query, tipo, tag, '', ''); }}>{tag}</button>
                    {/each}
                    {#if row.etiquetas.length > 3}<small>+{row.etiquetas.length - 3}</small>{/if}
                  </div>{/if}
                </div></div>
              </th>
              <td class="catalog-price">{moneda.format(row.precio)}</td>
              <td><div class="catalog-row-actions">
                {#if manager && tab === 'catalogo'}<button onclick={() => startEdit(row)}>Modificar</button>{/if}
                {#if canWrite}<button onclick={() => openAssignments(row)}>Asignaciones</button>{/if}
                <button onclick={() => openHistory(row)}>Historial</button>
              </div></td>
            {/snippet}
          </DirectoryTable>
        {:else if !error}
          <div class="catalog-empty"><ArticuloArt tipo={tipo || 'PRODUCTO'} /><h2>{query || tagFilter ? 'No encontramos coincidencias' : 'Todavía no hay registros'}</h2>
            {#if query || tagFilter || tipo}<button onclick={() => { draft = ''; tagDraft = ''; void load(0, '', '', '', '', ''); }}>Limpiar filtros</button>{/if}
          </div>
        {/if}
        <PageNavigation page={result.page} totalPages={result.totalPages} busy={loading} onpage={(page) => void load(page)} />
      </div>
      {#if editing}
        <aside class="catalog-panel" bind:this={editor}>
          <header class="catalog-inline"><h2 tabindex="-1">Modificar registro</h2><button aria-label="Cerrar edición" disabled={saving || reading} onclick={() => editing = undefined}><WorkspaceIcon name="close" size={18} /></button></header>
          {@render articuloForm()}
          <button class="catalog-state" disabled={saving} onclick={() => editing && confirmStatus(editing)}>{editing.activo ? 'Desactivar del catálogo' : 'Reactivar en el catálogo'}</button>
        </aside>
      {/if}
    </div>
  {:else}
    <div class="catalog-assignment">
      <header class="catalog-inline catalog-assignment-heading">
        <button disabled={saving} onclick={() => { ++version; item = undefined; assignmentEditor = false; }}>← Volver al listado</button>
        <ArticuloArt {item} />
        <div><h2>{item.nombre}</h2><p>Precios y etiquetas por empresa</p></div>
        {#if canWrite && item.activo && (manager || !assignments.length)}
          <button class="admin-primary" disabled={assignmentBusy} onclick={() => { if (manager) { pendingAssignments = []; formError = ''; bulkAssigning = true; } else startAssignment(); }}>{manager ? 'Asignar empresas' : scopedBranch ? 'Asignar a mi sucursal' : 'Asignar a mi empresa'}</button>
        {/if}
      </header>
      <div class="catalog-split" class:editing={assignmentEditor && !!assignment}>
      <div>
      {#if assignmentBusy}<Spinner size={42} mensaje="Cargando asignaciones…" />
      {:else if assignmentError}<p class="admin-feedback failed" role="alert">{assignmentError}</p>
      {:else if assignments.length}
        <DirectoryTable label="Asignaciones por empresa" rows={assignments} key={(row) => row.id}
          columns={[{ label: 'Empresa' }, { label: 'Precio', size: 'state' }, { label: 'Acciones', size: 'action' }]}>
          {#snippet cells(row)}
            <th scope="row"><div class="catalog-local"><strong>{scopedBranch?.nombre ?? row.empresa}</strong><small>{(scopedBranch ? row.activa && row.sucursales[0]?.activa : row.activa) ? 'Activa' : 'Inactiva'}{scopedBranch ? '' : ' · ' + row.sucursales.filter((branch) => branch.activa).length + ' sucursales'}</small><span>{row.etiquetas.join(' · ')}</span></div></th>
            <td class="catalog-price">{moneda.format(row.precio)}</td>
            <td><div class="catalog-row-actions">
              {#if item?.activo}<button onclick={() => startAssignment(row)}>Modificar</button>{/if}
              <button onclick={() => item && openHistory(item, row, 0, scopedBranch ? { id: scopedBranch.id, name: scopedBranch.nombre } : undefined)}>Historial</button>
              <button onclick={() => item && confirmStatus(item, row)}>{(scopedBranch ? row.sucursales[0]?.activa : row.activa) ? 'Desactivar' : 'Reactivar'}</button>
            </div></td>
          {/snippet}
        </DirectoryTable>
      {:else}<p class="catalog-hint">Este registro todavía no tiene asignaciones disponibles.</p>{/if}
      </div>
      {#if assignmentEditor && assignment}
        <aside class="catalog-panel" aria-label="Modificar asignación">
          <header class="catalog-inline"><h2>Modificar asignación</h2><button type="button" aria-label="Cerrar edición" disabled={saving} onclick={() => assignmentEditor = false}><WorkspaceIcon name="close" size={18} /></button></header>
          {@render assignmentForm()}
        </aside>
      {/if}
      </div>
    </div>
  {/if}
  {/if}
</section>

{#snippet articuloForm()}
  <form class="workspace-modal-form catalog-form" onsubmit={saveArticulo}>
    {@render articuloFields()}
    <footer><button type="button" disabled={saving || reading} onclick={() => editing = undefined}>Cancelar</button>
    <button class="admin-primary" disabled={saving || reading}>{saving ? 'Guardando…' : 'Guardar cambios'}</button></footer>
  </form>
{/snippet}

{#snippet articuloFields()}
    <div class="catalog-basics">
    {#if formError}<p role="alert" class="admin-feedback failed">{formError}</p>{/if}
    <fieldset><legend>Tipo <span class="required-mark" aria-hidden="true">*</span></legend><div class="catalog-type">
      <label><input type="radio" bind:group={formType} value="PRODUCTO" /> Producto</label>
      <label><input type="radio" bind:group={formType} value="SERVICIO" /> Servicio</label>
    </div></fieldset>
    <label><span>Nombre <span class="required-mark" aria-hidden="true">*</span></span><input bind:value={name} maxlength="160" required /></label>
    <label><span>Descripción <span class="required-mark" aria-hidden="true">*</span></span><textarea bind:value={description} maxlength="2000" rows="3" required></textarea></label>
    <div class="catalog-form-pair">
    <label><span>{manager ? 'Precio base (MXN)' : 'Tu precio (MXN)'} <span class="required-mark" aria-hidden="true">*</span></span><input type="number" bind:value={price} min="0" max="999999999999.99" step=".01" required /></label>
    <span>{manager ? 'Etiquetas generales' : 'Etiquetas locales'}</span>
    <TagsField bind:value={tags} label={manager ? 'Etiquetas generales' : scopedBranch ? 'Etiquetas de tu sucursal' : 'Etiquetas de tu empresa'} />
    </div>
    {#if !manager}<small>Tu precio y etiquetas también se usarán para iniciar el registro general.</small>{/if}
    <div class="catalog-upload">
      <ArticuloArt item={removing ? undefined : editing} tipo={formType} preview={preview || undefined} />
      <div class="catalog-file">
        <strong>Imagen del registro <small>Opcional</small></strong>
        <input type="file" accept="image/png,image/jpeg" aria-label="Seleccionar imagen" bind:this={fileInput} onchange={readImage} disabled={reading || saving} />
        <button type="button" class="catalog-pick-file" disabled={reading || saving} onclick={() => fileInput?.click()}>
          <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 16V4m-4 4 4-4 4 4M5 14v5a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-5"/></svg>
          {reading ? 'Leyendo imagen…' : fileName || (editing?.imagen && !removing ? 'Cambiar imagen' : 'Elegir imagen')}
        </button>
        <small>PNG o JPG · hasta 2 MB</small>
      </div>
      {#if upload || (editing?.imagen && !removing)}<button type="button" onclick={() => { preview = ''; upload = ''; fileName = ''; removing = true; if (fileInput) fileInput.value = ''; }}>Quitar</button>{/if}
    </div>
    </div>
{/snippet}

{#snippet tableAssignments(excluded: string[])}
  <SeleccionEmpresas selected={pendingAssignments.map((row) => row.empresaId)} {excluded} ontoggle={seleccion} />
  {#if pendingAssignments.length}
    <section class="assignment-group" aria-label="Configuración por empresa">
      <h2>Precios y etiquetas por empresa</h2>
      <WorkspaceTable label="Precio y etiquetas por empresa">
          <thead><tr><th scope="col">Empresa</th><th scope="col">Precio (MXN) <span class="required-mark" aria-hidden="true">*</span></th><th scope="col">Etiquetas</th></tr></thead>
          <tbody>
            {#each pendingAssignments as row (row.empresaId)}
              <tr>
                <th scope="row">{row.empresa}</th>
                <td><input aria-label={'Precio en ' + row.empresa} type="number" min="0" max="999999999999.99" step=".01" bind:value={row.precio} required /></td>
                <td><TagsField bind:value={row.tags} label={'Etiquetas de ' + row.empresa} /></td>
              </tr>
            {/each}
          </tbody>
      </WorkspaceTable>
    </section>
    <section class="assignment-group" aria-label="Cobertura por sucursal">
      <h2>Sucursales por empresa</h2>
      {#each pendingAssignments as row (row.empresaId)}
        <article class="assignment-branches">
          <header><h3>{row.empresa}</h3><small>{row.sucursales.filter((branch) => branch.activa).length} seleccionadas</small></header>
          <CoberturaSucursales empresaId={row.empresaId} companyPrice={row.precio} companyTags={row.tags} bind:values={row.sucursales} onbusy={(value) => row.loading = value} />
        </article>
      {/each}
    </section>
  {/if}
{/snippet}

{#snippet assignmentForm()}
  <form class="workspace-modal-form catalog-form" onsubmit={saveAssignment}>
    {#if formError}<p role="alert" class="admin-feedback failed">{formError}</p>{/if}
    {#if assignment}<label>Empresa <input value={assignment.empresa} readonly /></label>
    {:else}<EmpresaPicker bind:value={empresaId} fixed={manager ? null : alcance?.empresa} exclude={assignments.map((row) => row.empresaId)} />{/if}
    {#if scopedBranch}
      <small>Sucursal: {scopedBranch.nombre}</small>
      <label class="coverage-toggle"><input type="checkbox" bind:checked={ownAssignmentPrice} /> Precio propio</label>
      {#if ownAssignmentPrice}<label>Precio de sucursal (MXN) <input type="number" bind:value={assignmentPrice} step=".01" min="0" max="999999999999.99" required /></label>{/if}
      <label class="coverage-toggle"><input type="checkbox" bind:checked={ownAssignmentTags} /> Etiquetas propias</label>
      {#if ownAssignmentTags}<TagsField bind:value={assignmentTags} label="Etiquetas de sucursal" />{/if}
    {:else}
      <label>Precio en la empresa (MXN) <input type="number" bind:value={assignmentPrice} step=".01" min="0" max="999999999999.99" required /></label>
      <TagsField bind:value={assignmentTags} label="Etiquetas de empresa" />
    {/if}
    {#if !scopedBranch && empresaId}{#key empresaId}
      <CoberturaSucursales {empresaId} companyPrice={assignmentPrice} companyTags={assignmentTags} context={contextId || undefined} saved={assignment?.sucursales} bind:values={companyCoverage} onbusy={(value) => coverageBusy = value}
        onhistory={assignment ? (branch) => { if (item && assignment) void openHistory(item, assignment, 0, { id: branch.sucursalId, name: branch.nombre }); } : undefined} />
    {/key}{/if}
    <footer><button type="button" disabled={saving} onclick={() => assignmentEditor = false}>Cancelar</button><button class="admin-primary" disabled={saving || coverageBusy || !empresaId}>Guardar asignación</button></footer>
  </form>
{/snippet}

<WorkspaceModal open={assignmentEditor && !assignment} title="Asignar a empresa" busy={saving} onclose={() => assignmentEditor = false}>
  {@render assignmentForm()}
</WorkspaceModal>

<WorkspaceModal open={!!details} title={details?.nombre ?? 'Detalles del registro'} onclose={() => details = undefined}>
  {#if details}
    <div class="catalog-detail">
      <ArticuloArt item={details} />
      <div><small>{details.tipo === 'PRODUCTO' ? 'Producto' : 'Servicio'}</small><strong>{moneda.format(details.precio)} MXN</strong></div>
      <p>{details.descripcion}</p>
      {#if details.etiquetas.length}<div class="catalog-tags">{#each details.etiquetas as tag (tag)}<span>{tag}</span>{/each}</div>{/if}
    </div>
  {/if}
</WorkspaceModal>

<WorkspaceModal open={!!history} title="Historial de precios" onclose={() => history = undefined}>
  {#if history}
    <p>{history.item.nombre} · {history.branch?.name ?? history.assignment?.empresa ?? 'Precio base'}</p>
    {#if historyBusy}<Spinner size={38} mensaje="Cargando precios…" />
    {:else if historyError}<p class="admin-feedback failed" role="alert">{historyError}</p>
    {:else}
      <DirectoryTable label="Historial de precios" rows={prices.items} key={(row) => row.registrado + '/' + row.precio}
        columns={[{ label: 'Fecha y hora local' }, { label: 'Precio', size: 'state' }]}>
        {#snippet cells(row)}<th scope="row">{fecha.format(new Date(row.registrado))}</th><td>{moneda.format(row.precio)}</td>{/snippet}
      </DirectoryTable>
      <PageNavigation page={prices.page} totalPages={prices.totalPages} busy={historyBusy} onpage={(page) => { if (history) void openHistory(history.item, history.assignment, page, history.branch); }} />
    {/if}
  {/if}
</WorkspaceModal>

<WorkspaceModal open={!!status} title="Confirmar cambio de estado" busy={saving} onclose={() => status = undefined}>
  {#if status}<div class="workspace-modal-form">
    {#if formError}<p role="alert" class="admin-feedback failed">{formError}</p>{/if}
    <p>{status.item.nombre}{status.assignment ? ' en ' + status.assignment.empresa : ''} quedará {(scopedBranch && status.assignment ? status.assignment.sucursales[0]?.activa : status.assignment?.activa ?? status.item.activo) ? 'inactivo' : 'activo'}.</p>
    <footer><button type="button" disabled={saving} onclick={() => status = undefined}>Cancelar</button><button class="admin-primary" disabled={saving} onclick={saveStatus}>Confirmar</button></footer>
  </div>{/if}
</WorkspaceModal>
