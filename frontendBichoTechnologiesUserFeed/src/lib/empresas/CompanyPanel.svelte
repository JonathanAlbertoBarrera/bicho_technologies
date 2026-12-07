<script lang="ts">
  import { onMount, tick } from 'svelte';
  import { AuthError, sessionRequest } from '../auth/client';
  import DirectoryTable from '../common/components/DirectoryTable.svelte';
  import PageNavigation from '../common/components/PageNavigation.svelte';
  import WorkspaceSearch from '../auth/WorkspaceSearch.svelte';
  import mascot from '../../assets/bichoTecMascota.webp';
  import SucursalesPanel from './SucursalesPanel.svelte';
  import WorkspaceModal from '../auth/WorkspaceModal.svelte';
  import WorkspaceIcon from '../auth/WorkspaceIcon.svelte';
  import Icon from '../common/components/Icono.svelte';
  import Spinner from '../common/components/BichoSpinner.svelte';
  import './companies.css';

  let { grants }: { grants: string[] } = $props();
  interface Summary { id: string; nombre: string; activa: boolean }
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
  let editConfirmation = $state<{ id: string; before: string; after: string }>();
  let receipt = $state<{ title: string; name: string }>();

  $effect(() => {
    if (!receipt) return;
    const timeout = setTimeout(() => { receipt = undefined; }, 5000);
    return () => clearTimeout(timeout);
  });
  let updating = $state('');
  let feedback = $state<{ text: string; error: boolean }>();
  let panel = $state<Panel>();
  let branchCompany = $state<Summary>();
  let company = $state<Summary | Empresa>();
  let name = $state('');
  let firstBranch = $state({ nombre: '', pais: '', estado: '', direccion: '' });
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
    panelError = '';
    detailLoading = Boolean(source && consultar);
    panel = mode;
    if (mode === 'create') { firstBranch = { nombre: '', pais: '', estado: '', direccion: '' }; drawer?.close(); return; }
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
    if (panel === 'create') void persist(nextName);
    else if (panel === 'edit' && company && nextName !== company.nombre) {
      panelError = '';
      editConfirmation = { id: company.id, before: company.nombre, after: nextName };
    }
  }

  async function confirmEdit() {
    if (!editConfirmation) return;
    const { id, after } = editConfirmation;
    await persist(after, id);
  }

  async function persist(nextName: string, id?: string) {
    if (saving) return;
    saving = true;
    panelError = '';
    feedback = undefined;
    try {
      const record = await sessionRequest<Empresa>(id ? base + '/' + id : base + '/alta', id ? 'PUT' : 'POST', id ? { nombre: nextName } : { nombre: nextName, sucursal: firstBranch });
      listing.items = listing.items.map((item) => item.id === record.id ? record : item);
      saving = false;
      editConfirmation = undefined;
      closePanel();
      await tick();
      receipt = { title: id ? 'Cambios guardados' : 'Empresa y sucursal registradas', name: record.nombre };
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
                      <button class="company-switch" type="button" role="switch" aria-checked={row.activa} aria-label={'Empresa activa: ' + row.nombre}
                        disabled={busy || saving || !!updating} onclick={() => requestStatus(row)}><span></span></button>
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
    <fieldset class="first-branch"><legend>Primera sucursal</legend>
      <label>Nombre de la sucursal (opcional)<input bind:value={firstBranch.nombre} maxlength="160" placeholder={name.trim() ? name.trim() + ' - sucursal 1' : 'Se usa el nombre de la empresa'} disabled={saving} /></label>
      <div class="first-branch-location">
        <label><span>País <span class="required-mark" aria-hidden="true">*</span></span><input bind:value={firstBranch.pais} maxlength="80" required disabled={saving} /></label>
        <label><span>Estado o provincia <span class="required-mark" aria-hidden="true">*</span></span><input bind:value={firstBranch.estado} maxlength="100" required disabled={saving} /></label>
      </div>
      <label>Dirección (opcional)<input bind:value={firstBranch.direccion} maxlength="250" disabled={saving} /></label>
    </fieldset>
              <footer><button type="button" disabled={saving} onclick={closePanel}>Cancelar</button>
              <button class="admin-primary" disabled={saving || busy || !!updating || !name.trim() || name.trim() === company?.nombre}>{saving ? 'Guardando…' : 'Guardar cambios'}</button></footer>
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

<WorkspaceModal open={panel === 'create'} title="Nueva empresa" busy={saving} onclose={closePanel}>
  <form class="workspace-modal-form" onsubmit={save}>
    {#if panelError}<p class="admin-feedback failed" role="alert">{panelError}</p>{/if}
    <label for="new-company-name">Nombre de la empresa <span class="required-mark" aria-hidden="true">*</span></label>
    <input id="new-company-name" bind:value={name} required maxlength="160" placeholder="Ej. Mercado del Centro" disabled={saving} />
    <footer><button type="button" disabled={saving} onclick={closePanel}>Cancelar</button>
    <button class="admin-primary" disabled={saving || busy || !!updating || !name.trim()}>{saving ? 'Guardando…' : 'Registrar empresa'}</button></footer>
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
        <div><dt>Nombre actual</dt><dd>{editConfirmation.before}</dd></div>
        <div class="company-change-next"><dt>Nombre nuevo</dt><dd>{editConfirmation.after}</dd></div>
      </dl>
      <footer><button type="button" disabled={saving} onclick={() => editConfirmation = undefined}>Cancelar</button>
      <button type="button" class="admin-primary" disabled={saving} onclick={confirmEdit}>{saving ? 'Guardando…' : 'Confirmar cambios'}</button></footer>
    </div>
  {/if}
</WorkspaceModal>

<div class="company-receipt-anchor">
  <div role="status" aria-atomic="true">
    {#if receipt}
      <div class="company-receipt">
        <div class="company-receipt-art" aria-hidden="true">
          <img src={mascot} width="42" height="42" alt="" />
          <svg class="company-receipt-check" viewBox="0 0 24 24" width="21" height="21" fill="none"><path d="m6 12 4 4 8-8" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/></svg>
        </div>
        <div class="company-receipt-message"><strong>{receipt.title}</strong><span>{receipt.name}</span></div>
        <button type="button" aria-label="Cerrar aviso" onclick={() => receipt = undefined}><WorkspaceIcon name="close" size={17} /></button>
      </div>
    {/if}
  </div>
</div>
