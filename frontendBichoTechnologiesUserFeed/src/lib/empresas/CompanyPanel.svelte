<script lang="ts">
  import { onMount, tick } from 'svelte';
  import { AuthError, sessionRequest } from '../auth/client';
  import WorkspaceTable from '../common/components/WorkspaceTable.svelte';
  import DirectoryTable from '../common/components/DirectoryTable.svelte';
  import PageNavigation from '../common/components/PageNavigation.svelte';
  import WorkspaceSearch from '../auth/WorkspaceSearch.svelte';
  import WorkspaceReceipt from '../auth/WorkspaceReceipt.svelte';
  import StatusSwitch from '../auth/StatusSwitch.svelte';
  import SucursalesPanel from './SucursalesPanel.svelte';
  import WorkspaceModal from '../auth/WorkspaceModal.svelte';
  import WorkspaceIcon from '../auth/WorkspaceIcon.svelte';
  import Icon from '../common/components/Icono.svelte';
  import Spinner from '../common/components/BichoSpinner.svelte';
  import './companies.css';

  let { grants }: { grants: string[] } = $props();
  interface Summary { id: string; nombre: string; activa: boolean; tipoEstablecimientoId?: string | null }
  interface Empresa extends Summary { createdAt: string; updatedAt: string }
  interface Page { items: Summary[]; page: number; hasNext: boolean; totalPages: number }
  type Panel = 'create' | 'edit' | 'detail';
  const base = '/api/empresas';
  const listar = $derived(grants.includes('EMPRESA_LISTAR'));
  const consultar = $derived(grants.includes('EMPRESA_CONSULTAR'));
  const crear = $derived(grants.includes('EMPRESA_CREAR'));
  const editar = $derived(grants.includes('EMPRESA_EDITAR'));
  const cambiar = $derived(grants.includes('EMPRESA_CAMBIAR_ESTATUS'));
  const filters = [{ value: '', name: 'Todas' }, { value: 'true', name: 'Activas' }, { value: 'false', name: 'Inactivas' }];
  let listing = $state<Page>({ items: [], page: 0, hasNext: false, totalPages: 0 });
  let filter = $state('');
  let draft = $state('');
  let query = $state('');
  let loaded = $state(false);
  let busy = $state(false);
  let saving = $state(false);
  let editConfirmation = $state<{ id: string; before: string; after: string; beforeType: string; typeId: string }>();
  let receipt = $state<{ title: string; name: string }>();

  let updating = $state('');
  let feedback = $state<{ text: string; error: boolean }>();
  let panel = $state<Panel>();
  let branchCompany = $state<Summary>();
  let company = $state<Summary | Empresa>();
  let name = $state('');
  let branchKey = 0;
  const emptyBranch = () => ({ key: ++branchKey, nombre: '', pais: '', estado: '', direccion: '' });
  let branches = $state([emptyBranch()]);
  let typeId = $state('');
  let types = $state<{ id: string; nombre: string }[]>([]);
  let typesLoading = $state(false);
  let typesError = $state('');
  const requiredMark = '*';

  async function loadTypes() {
    if (typesLoading) return;
    typesError = '';
    typesLoading = true;
    try {
      types = await sessionRequest<typeof types>(base + '/tipos-establecimiento');
    } catch (error) {
      typesError = failure(error);
    } finally {
      typesLoading = false;
    }
  }

  const branchNames = $derived.by(() => {
    const companyName = name.trim();
    const used = new Set<string>();
    let sequence = 1;
    return branches.map((row) => {
      const custom = row.nombre.trim();
      let proposed = custom;
      if (companyName && (!custom || custom.toLowerCase() === companyName.toLowerCase())) {
        do {
          const suffix = ' - sucursal ' + sequence++;
          proposed = companyName.slice(0, 160 - suffix.length).trimEnd() + suffix;
        } while (used.has(proposed.toLowerCase()));
      }
      used.add(proposed.toLowerCase());
      return proposed;
    });
  });

  async function addBranch() {
    const branch = emptyBranch();
    branches.push(branch);
    await tick();
    document.getElementById('new-branch-' + branch.key)?.focus();
  }

  function typeName(id?: string | null) {
    return id ? types.find((type) => type.id === id)?.nombre ?? 'Tipo actual (inactivo)' : 'Sin clasificar';
  }
  let panelError = $state('');
  let detailLoading = $state(false);
  let drawer = $state<HTMLDialogElement>();
  let confirmation = $state<HTMLDialogElement>();
  let pendingStatus = $state<Summary>();
  let openButton: HTMLElement | null;
  let version = 0;
  const panelTitle = $derived(panel === 'create' ? 'Nueva empresa' : panel === 'edit' ? 'Modificar empresa' : 'Detalles de empresa');

  function failure(error: unknown) {
    return error instanceof AuthError ? error.message : 'No se pudo conectar con la API.';
  }

  async function load(page = listing.page, nextFilter = filter, nextQuery = query) {
    if (!listar) return;
    busy = true;
    try {
      const params = new URLSearchParams({ page: String(page) });
      if (nextQuery) params.set('nombre', nextQuery);
      if (nextFilter) params.set('activa', nextFilter);
      const result = await sessionRequest<Page>(base + '?' + params);
      if (page > 0 && !result.items.length) {
        await load(Math.min(page - 1, Math.max(0, result.totalPages - 1)), nextFilter, nextQuery);
        return;
      }
      listing = result;
      filter = nextFilter;
      query = nextQuery;
      loaded = true;
    } catch (error) {
      feedback = { text: failure(error), error: true };
    } finally {
      busy = false;
    }
  }

  const compact = matchMedia('(width < 1050px)');
  function syncDrawer() {
    if (panel !== 'edit' || !drawer) return;
    if (drawer.open) drawer?.close();
    if (compact.matches) drawer.showModal();
    else drawer.show();
  }

  onMount(() => {
    compact.addEventListener('change', syncDrawer);
    void load(0);
    return () => compact.removeEventListener('change', syncDrawer);
  });

  async function openPanel(mode: Panel, source?: Summary) {
    const current = ++version;
    openButton = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    company = source;
    name = source?.nombre ?? '';
    typeId = source?.tipoEstablecimientoId ?? '';
    if (mode !== 'detail') void loadTypes();
    panelError = '';
    detailLoading = Boolean(source && consultar);
    panel = mode;
    if (mode === 'create') { branches = [emptyBranch()]; drawer?.close(); return; }
    if (mode === 'edit') {
      if (!drawer?.open) syncDrawer();
      await tick();
      drawer?.querySelector<HTMLInputElement>('input')?.focus();
    }
    if (!source || !consultar) return;
    try {
      const result = await sessionRequest<Empresa>(base + '/' + source.id);
      if (current === version) {
        if (name === source.nombre) name = result.nombre;
        if (typeId === (source.tipoEstablecimientoId ?? '')) typeId = result.tipoEstablecimientoId ?? '';
        company = result;
      }
    } catch (error) {
      if (current === version) panelError = failure(error);
    } finally {
      if (current === version) detailLoading = false;
    }
  }

  function closePanel() {
    if (saving) return;
    ++version;
    panel = undefined;
    drawer?.close();
    openButton?.focus();
  }

  function save(event: SubmitEvent) {
    event.preventDefault();
    const nextName = name.trim();
    if (saving || busy || updating || !nextName) return;
    if (panel === 'create' && typeId) void persist(nextName);
    else if (panel === 'edit' && company && (nextName !== company.nombre || typeId !== (company.tipoEstablecimientoId ?? ''))) {
      panelError = '';
      editConfirmation = { id: company.id, before: company.nombre, after: nextName, beforeType: typeName(company.tipoEstablecimientoId), typeId };
    }
  }

  async function confirmEdit() {
    if (!editConfirmation) return;
    const { id, after, typeId: nextType } = editConfirmation;
    await persist(after, id, nextType);
  }

  async function persist(nextName: string, id?: string, nextType = typeId) {
    if (saving) return;
    saving = true;
    panelError = '';
    feedback = undefined;
    try {
      const record = await sessionRequest<Empresa>(id ? base + '/' + id : base + '/alta', id ? 'PUT' : 'POST', id ? { nombre: nextName, tipoEstablecimientoId: nextType || null } : {
        nombre: nextName, tipoEstablecimientoId: nextType,
        sucursales: branches.map(({ nombre, pais, estado, direccion }) => ({ nombre, pais, estado, direccion })),
      });
      listing.items = listing.items.map((item) => item.id === record.id ? record : item);
      saving = false;
      editConfirmation = undefined;
      closePanel();
      await tick();
      receipt = { title: id ? 'Cambios guardados' : 'Empresa y sucursales registradas', name: record.nombre };
      await load(id ? listing.page : 0);
    } catch (error) {
      editConfirmation = undefined;
      panelError = failure(error);
    } finally {
      saving = false;
    }
  }

  async function confirmStatus() {
    const row = pendingStatus;
    if (!row) return;
    confirmation?.close();
    pendingStatus = undefined;
    await toggleStatus(row);
  }

  async function requestStatus(row: Summary) {
    pendingStatus = row;
    await tick();
    confirmation?.showModal();
    confirmation?.querySelector('button')?.focus();
  }

  async function toggleStatus(row: Summary) {
    if (updating || busy || saving) return;
    updating = row.id;
    feedback = undefined;
    try {
      const record = await sessionRequest<Empresa>(base + '/' + row.id + '/estatus', 'PATCH', { activa: !row.activa });
      listing.items = listing.items.map((item) => item.id === row.id ? record : item);
      if (company?.id === row.id) {
        ++version;
        detailLoading = false;
        company = record;
      }
      receipt = { title: record.activa ? 'Empresa activada' : 'Empresa desactivada', name: record.nombre };
      if (filter) await load();
    } catch (error) {
      feedback = { text: failure(error), error: true };
    } finally {
      updating = '';
    }
  }

  function initials(value: string) {
    return value.trim().split(/\s+/).slice(0, 2).map((word) => [...word][0]).join('').toLocaleUpperCase('es-MX');
  }

  const date = new Intl.DateTimeFormat('es-MX', { dateStyle: 'medium' });
</script>

<svelte:window onkeydown={(event) => {
  if (event.key === 'Escape' && drawer?.open && !compact.matches && !confirmation?.open) closePanel();
}} />

{#if branchCompany}
  <SucursalesPanel empresaId={branchCompany.id} nombre={branchCompany.nombre} {editar} {cambiar} back={() => branchCompany = undefined} />
{:else}
<section class="companies" aria-labelledby="company-title">
  <header class="workspace-heading company-heading">
    <div><h1 id="company-title">Empresas y sucursales</h1><p>Directorio de negocios registrados.</p></div>
    {#if crear}<button class="admin-primary" disabled={saving || !!updating} onclick={() => openPanel('create')}><Icon nombre="agregar" size={19} animado={false} /> Nueva empresa</button>{/if}
  </header>
  {#if feedback}<p class="admin-feedback" class:failed={feedback.error} role={feedback.error ? 'alert' : 'status'}>{feedback.text}</p>{/if}

  <div class="company-layout" class:with-panel={panel === 'edit'}>
    <div class="company-directory" aria-busy={busy}>
      {#if listar}
        <div class="company-controls">
        <WorkspaceSearch bind:value={draft} label="Buscar empresa por nombre" maxLength={160} busy={busy || saving || !!updating} onsearch={(term) => { feedback = undefined; void load(0, filter, term); }} />
        <div class="company-filters" role="group" aria-label="Filtrar por estado">
          {#each filters as option (option.value)}
            <button aria-pressed={filter === option.value} disabled={busy || saving || !!updating} onclick={() => { feedback = undefined; void load(0, option.value); }}>{option.name}</button>
          {/each}
        </div>
        </div>
        {#if !loaded && busy}<div class="company-empty"><Spinner size={54} mensaje="Cargando empresas…" /></div>
        {:else if !loaded}<div class="company-empty"><button onclick={() => load(0)}>Volver a intentar</button></div>
        {:else if listing.items.length}
          <DirectoryTable label="Directorio de empresas" rows={listing.items} key={(row) => row.id} selected={panel === 'edit' ? company?.id : undefined}
            columns={[{ label: 'Empresa' }, { label: 'Acciones', size: 'wide-action' }, { label: 'Estado', size: 'state' }]}>
            {#snippet cells(row)}
                    <th scope="row"><div class="company-name"><span class="company-monogram" class:inactive={!row.activa} aria-hidden="true">{initials(row.nombre)}</span><strong>{row.nombre}</strong></div></th>
                    <td><div class="company-actions">
                    {#if editar}
                      <button aria-label={'Modificar ' + row.nombre} disabled={saving || !!updating} onclick={() => openPanel('edit', row)}><Icon nombre="editar" size={17} animado={false} /> <span>Modificar</span></button>
                    {:else if consultar}
                      <button aria-label={'Ver detalles de ' + row.nombre} disabled={saving} onclick={() => openPanel('detail', row)}><span>Ver detalles</span> <Icon nombre="flechaDerecha" size={17} animado={false} /></button>
                    {/if}
                    <button type="button" disabled={busy || saving || !!updating} aria-label={'Sucursales de ' + row.nombre} onclick={() => { closePanel(); branchCompany = row; }}><WorkspaceIcon name="companies" size={17} /><span>Sucursales</span></button>
                  </div></td>
                    <td><div class="company-status" class:active={row.activa}>
                    {#if cambiar}
                      <StatusSwitch active={row.activa} label={'Empresa activa: ' + row.nombre}
                        disabled={busy || saving || !!updating} onclick={() => requestStatus(row)} />
                    {:else}<span class="company-status-dot"></span>{/if}
                    <span>{updating === row.id ? 'Guardando…' : row.activa ? 'Activa' : 'Inactiva'}</span>
                  </div></td>
            {/snippet}
          </DirectoryTable>
        {:else}
          <div class="company-empty">
            <span class="company-empty-art"><WorkspaceIcon name="companies" size={48} /></span>
            <h2>{filter || query ? 'No encontramos empresas' : 'Tu directorio empieza aquí'}</h2>
            {#if filter || query}<button disabled={busy} onclick={() => { draft = ''; void load(0, '', ''); }}>Limpiar búsqueda y filtros</button>
            {:else if crear}<button onclick={() => openPanel('create')}>Registrar la primera empresa</button>
            {:else}<p>Aún no hay empresas registradas.</p>{/if}
          </div>
        {/if}
        <PageNavigation page={listing.page} totalPages={listing.totalPages} busy={busy || saving || !!updating || !loaded} onpage={(page) => void load(page)} />
      {:else}
        <div class="company-empty"><p>Tu rol no tiene acceso al directorio de empresas.</p></div>
      {/if}
    </div>

    <dialog class="company-panel" aria-labelledby="company-panel-title" bind:this={drawer}
      oncancel={(event) => { event.preventDefault(); closePanel(); }}
      onclick={(event) => { if (event.target === drawer) closePanel(); }}>
      {#if panel === 'edit'}
        <div class="company-panel-body">
          <header>
            <span>{panelTitle}</span>
            <button type="button" aria-label="Cerrar panel" disabled={saving} onclick={closePanel}><WorkspaceIcon name="close" size={19} /></button>
          </header>
          <div class="company-panel-identity">
            <span class="company-monogram" aria-hidden="true">{#if company}{initials(company.nombre)}{:else}<WorkspaceIcon name="companies" size={25} />{/if}</span>
            <h2 id="company-panel-title" tabindex="-1">{company?.nombre ?? panelTitle}</h2>
            {#if company}<span class="admin-pill" class:on={company.activa}>{company.activa ? 'Activa' : 'Inactiva'}</span>{/if}
          </div>
          {#if panelError}<p class="admin-feedback failed" role="alert">{panelError}</p>{/if}
          <form onsubmit={save}>
              <label for="company-name">Nombre de la empresa <span class="required-mark" aria-hidden="true">*</span></label>
              <input id="company-name" bind:value={name} required maxlength="160" placeholder="Ej. Mercado del Centro" disabled={saving} />
              {@render establishmentField(false)}
              <footer><button type="button" disabled={saving} onclick={closePanel}>Cancelar</button>
              <button class="admin-primary" disabled={saving || busy || !!updating || !name.trim() || (name.trim() === company?.nombre && typeId === (company?.tipoEstablecimientoId ?? ''))}>{saving ? 'Guardando…' : 'Guardar cambios'}</button></footer>
          </form>
          {#if detailLoading}<Spinner size={29} mensaje="Cargando detalles…" />
          {:else if consultar && company && 'createdAt' in company}
            <dl><div><dt>Registrada</dt><dd>{date.format(new Date(company.createdAt))}</dd></div>
            <div><dt>Última actualización</dt><dd>{date.format(new Date(company.updatedAt))}</dd></div></dl>
          {/if}
        </div>
      {/if}
    </dialog>
  </div>
  <dialog class="company-confirm" aria-labelledby="company-confirm-title" aria-describedby="company-confirm-copy" bind:this={confirmation} onclose={() => { if (!confirmation?.open) pendingStatus = undefined; }}>
    {#if pendingStatus}
      <div class="company-confirm-body">
        <span class="company-confirm-icon"><WorkspaceIcon name="companies" size={25} /></span>
        <h2 id="company-confirm-title">{pendingStatus.activa ? 'Desactivar empresa' : 'Activar empresa'}</h2>
        <p id="company-confirm-copy"><strong>{pendingStatus.nombre}</strong> quedará {pendingStatus.activa ? 'inactiva' : 'activa'}.</p>
        <footer>
          <button type="button" onclick={() => confirmation?.close()}>Cancelar</button>
          <button type="button" class="admin-primary" class:deactivate={pendingStatus.activa} onclick={confirmStatus}>{pendingStatus.activa ? 'Desactivar' : 'Activar'}</button>
        </footer>
      </div>
    {/if}
  </dialog>
</section>
{/if}

{#snippet establishmentField(required: boolean)}
  <label class="company-type-field">
    <span>Tipo de establecimiento {#if required}<span class="required-mark" aria-hidden="true">{requiredMark}</span>{/if}</span>
    <select bind:value={typeId} {required} disabled={saving || typesLoading || !!typesError}>
      <option value="" disabled>Selecciona un tipo</option>
      {#if company?.tipoEstablecimientoId && !types.some((type) => type.id === company?.tipoEstablecimientoId)}
        <option value={company.tipoEstablecimientoId}>Tipo actual (inactivo)</option>
      {/if}
      {#each types as type (type.id)}<option value={type.id}>{type.nombre}</option>{/each}
    </select>
  </label>
  {#if typesLoading}<small role="status">Cargando tipos de establecimiento…</small>
  {:else if typesError}<p role="alert">{typesError} <button type="button" onclick={loadTypes}>Reintentar</button></p>
  {:else if !types.length}<small>Hace falta un tipo activo en Catálogos del sistema.</small>{/if}
{/snippet}

<WorkspaceModal open={panel === 'create'} title="Nueva empresa" busy={saving} table onclose={closePanel}>
  <form class="workspace-modal-form company-create" onsubmit={save}>
    {#if panelError}<p class="admin-feedback failed" role="alert">{panelError}</p>{/if}
    <div class="company-create-fields">
      <label><span>Nombre de la empresa <span class="required-mark" aria-hidden="true">{requiredMark}</span></span>
        <input bind:value={name} required maxlength="160" placeholder="Ej. Mercado del Centro" disabled={saving} />
      </label>
      <div>{@render establishmentField(true)}</div>
    </div>
    <section class="company-branches-editor" aria-labelledby="create-branches-heading">
      <div class="company-branches-heading">
        <div><h3 id="create-branches-heading">Sucursales</h3><p>Todas heredan el tipo de establecimiento de la empresa.</p></div>
        <button type="button" disabled={saving || branches.length >= 100} onclick={addBranch}><WorkspaceIcon name="add" size={17} /> Agregar sucursal</button>
      </div>
      <WorkspaceTable label="Sucursales de la nueva empresa" layout="branches">
        <colgroup><col class="branch-index" /><col /><col class="branch-location" /><col class="branch-location" /><col />{#if branches.length > 1}<col class="branch-action" />{/if}</colgroup>
        <thead><tr><th scope="col">#</th><th scope="col">Sucursal</th><th scope="col">País <span class="required-mark">*</span></th><th scope="col">Estado <span class="required-mark">*</span></th><th scope="col">Dirección <small>Opcional</small></th>{#if branches.length > 1}<th scope="col">Quitar</th>{/if}</tr></thead>
        <tbody>
          {#each branches as row, index (row.key)}
            <tr>
              <th scope="row">{index + 1}</th>
              <td><input id={'new-branch-' + row.key} aria-label={'Nombre de sucursal ' + (index + 1)} value={row.nombre || branchNames[index]} onfocus={(event) => event.currentTarget.select()} placeholder={'Sucursal ' + (index + 1)} oninput={(event) => row.nombre = event.currentTarget.value} maxlength="160" disabled={saving} /></td>
              <td><input aria-label={'País de sucursal ' + (index + 1)} bind:value={row.pais} placeholder="Ej. México" maxlength="80" required disabled={saving} /></td>
              <td><input aria-label={'Estado de sucursal ' + (index + 1)} bind:value={row.estado} placeholder="Ej. Jalisco" maxlength="100" required disabled={saving} /></td>
              <td><input aria-label={'Dirección de sucursal ' + (index + 1)} bind:value={row.direccion} maxlength="250" disabled={saving} /></td>
              {#if branches.length > 1}<td><button type="button" class="admin-icon-button" aria-label={'Quitar sucursal ' + (index + 1)} disabled={saving} onclick={() => branches = branches.filter((branch) => branch.key !== row.key)}><WorkspaceIcon name="close" size={17} /></button></td>{/if}
            </tr>
          {/each}
        </tbody>
      </WorkspaceTable>
    </section>
    <footer><button type="button" disabled={saving} onclick={closePanel}>Cancelar</button>
    <button class="admin-primary" disabled={saving || busy || !!updating || !name.trim() || !typeId}>{saving ? 'Guardando…' : 'Registrar empresa'}</button></footer>
  </form>
</WorkspaceModal>

<WorkspaceModal open={panel === 'detail'} title={company?.nombre ?? 'Detalles de empresa'} onclose={closePanel}>
  <div class="company-detail-modal">
    {#if company}<span class="admin-pill" class:on={company.activa}>{company.activa ? 'Activa' : 'Inactiva'}</span>{/if}
    {#if panelError}<p class="admin-feedback failed" role="alert">{panelError}</p>
    {:else if detailLoading}<Spinner size={29} mensaje="Cargando detalles…" />
    {:else if consultar && company && 'createdAt' in company}
      <dl><div><dt>Registrada</dt><dd>{date.format(new Date(company.createdAt))}</dd></div>
      <div><dt>Última actualización</dt><dd>{date.format(new Date(company.updatedAt))}</dd></div></dl>
    {/if}
  </div>
</WorkspaceModal>

<WorkspaceModal open={!!editConfirmation} title="Confirmar modificación" busy={saving} onclose={() => editConfirmation = undefined}>
  {#if editConfirmation}
    <div class="workspace-modal-form">
      <dl class="company-change">
        <div><dt>Actual</dt><dd>{editConfirmation.before}</dd><dd>{editConfirmation.beforeType}</dd></div>
        <div class="company-change-next"><dt>Propuesto</dt><dd>{editConfirmation.after}</dd><dd>{typeName(editConfirmation.typeId)}</dd></div>
      </dl>
      <footer><button type="button" disabled={saving} onclick={() => editConfirmation = undefined}>Cancelar</button>
      <button type="button" class="admin-primary" disabled={saving} onclick={confirmEdit}>{saving ? 'Guardando…' : 'Confirmar cambios'}</button></footer>
    </div>
  {/if}
</WorkspaceModal>

<WorkspaceReceipt {receipt} onclose={() => receipt = undefined} />
