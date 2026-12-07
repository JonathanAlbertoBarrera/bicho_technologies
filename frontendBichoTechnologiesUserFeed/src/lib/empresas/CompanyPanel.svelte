<script lang="ts">
  import { onMount, tick } from 'svelte';
  import { AuthError, sessionRequest } from '../auth/client';
  import WorkspaceIcon from '../auth/WorkspaceIcon.svelte';
  import Icon from '../common/components/Icono.svelte';
  import Spinner from '../common/components/BichoSpinner.svelte';
  import './companies.css';

  let { grants }: { grants: string[] } = $props();
  interface Summary { id: string; nombre: string; activa: boolean }
  interface Empresa extends Summary { createdAt: string; updatedAt: string }
  interface Page { items: Summary[]; page: number; hasNext: boolean }
  type Panel = 'create' | 'edit' | 'detail';
  const base = '/api/empresas';
  const listar = $derived(grants.includes('EMPRESA_LISTAR'));
  const consultar = $derived(grants.includes('EMPRESA_CONSULTAR'));
  const crear = $derived(grants.includes('EMPRESA_CREAR'));
  const editar = $derived(grants.includes('EMPRESA_EDITAR'));
  const cambiar = $derived(grants.includes('EMPRESA_CAMBIAR_ESTATUS'));
  const filters = [{ value: '', name: 'Todas' }, { value: 'true', name: 'Activas' }, { value: 'false', name: 'Inactivas' }];
  let listing = $state<Page>({ items: [], page: 0, hasNext: false });
  let filter = $state('');
  let loaded = $state(false);
  let busy = $state(false);
  let saving = $state(false);
  let updating = $state('');
  let feedback = $state<{ text: string; error: boolean }>();
  let panel = $state<Panel>();
  let company = $state<Summary | Empresa>();
  let name = $state('');
  let panelError = $state('');
  let detailLoading = $state(false);
  let drawer: HTMLDialogElement;
  let confirmation: HTMLDialogElement;
  let pendingStatus = $state<Summary>();
  let openButton: HTMLElement | null;
  let version = 0;
  const panelTitle = $derived(panel === 'create' ? 'Nueva empresa' : panel === 'edit' ? 'Modificar empresa' : 'Detalles de empresa');

  function failure(error: unknown) {
    return error instanceof AuthError ? error.message : 'No se pudo conectar con la API.';
  }

  async function load(page = listing.page, nextFilter = filter) {
    if (!listar) return;
    busy = true;
    try {
      const params = new URLSearchParams({ page: String(page) });
      if (nextFilter) params.set('activa', nextFilter);
      const result = await sessionRequest<Page>(base + '?' + params);
      if (page > 0 && !result.items.length) {
        await load(page - 1, nextFilter);
        return;
      }
      listing = result;
      filter = nextFilter;
      loaded = true;
    } catch (error) {
      feedback = { text: failure(error), error: true };
    } finally {
      busy = false;
    }
  }

  const compact = matchMedia('(width < 1050px)');
  function syncDrawer() {
    if (!panel) return;
    if (drawer.open) drawer.close();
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
    if (!drawer.open) syncDrawer();
    await tick();
    drawer.querySelector<HTMLElement>(mode === 'detail' ? 'h2' : 'input')?.focus();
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
    drawer.close();
    openButton?.focus();
  }

  async function save(event: SubmitEvent) {
    event.preventDefault();
    if (saving || busy || updating || !name.trim() || !panel || panel === 'detail') return;
    saving = true;
    panelError = '';
    feedback = undefined;
    const creating = panel === 'create';
    try {
      const record = await sessionRequest<Empresa>(creating ? base : base + '/' + company?.id, creating ? 'POST' : 'PUT', { nombre: name.trim() });
      listing.items = listing.items.map((item) => item.id === record.id ? record : item);
      saving = false;
      closePanel();
      feedback = { text: creating ? 'Empresa registrada.' : 'Cambios guardados.', error: false };
      await load(creating ? 0 : listing.page);
    } catch (error) {
      panelError = failure(error);
    } finally {
      saving = false;
    }
  }

  async function confirmStatus() {
    const row = pendingStatus;
    if (!row) return;
    confirmation.close();
    pendingStatus = undefined;
    await toggleStatus(row);
  }

  async function requestStatus(row: Summary) {
    pendingStatus = row;
    await tick();
    confirmation.showModal();
    confirmation.querySelector('button')?.focus();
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
      feedback = { text: record.nombre + (record.activa ? ' quedó activa.' : ' quedó inactiva.'), error: false };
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

<section class="companies" aria-labelledby="company-title">
  <header class="company-heading">
    <h1 id="company-title">Empresas</h1>
    {#if crear}<button class="admin-primary" disabled={saving || !!updating} onclick={() => openPanel('create')}><Icon nombre="agregar" size={19} animado={false} /> Nueva empresa</button>{/if}
  </header>
  {#if feedback}<p class="admin-feedback" class:failed={feedback.error} role={feedback.error ? 'alert' : 'status'}>{feedback.text}</p>{/if}

  <div class="company-layout" class:with-panel={panel}>
    <div class="company-directory" aria-busy={busy}>
      {#if listar}
        <div class="company-controls">
        <div class="company-filters" role="group" aria-label="Filtrar por estado">
          {#each filters as option (option.value)}
            <button aria-pressed={filter === option.value} disabled={busy || saving || !!updating} onclick={() => { feedback = undefined; void load(0, option.value); }}>{option.name}</button>
          {/each}
        </div>
        </div>
        {#if !loaded && busy}<div class="company-empty"><Spinner size={54} mensaje="Cargando empresas…" /></div>
        {:else if !loaded}<div class="company-empty"><button onclick={() => load(0)}>Volver a intentar</button></div>
        {:else if listing.items.length}
          <div class="company-records">
            <table aria-label="Directorio de empresas">
              <thead><tr><th scope="col">Empresa</th><th scope="col">Acciones</th><th scope="col">Estado</th></tr></thead>
              <tbody>
                {#each listing.items as row (row.id)}
                  <tr class:current={company?.id === row.id && panel}>
                    <th scope="row"><div class="company-name"><span class="company-monogram" class:inactive={!row.activa} aria-hidden="true">{initials(row.nombre)}</span><strong>{row.nombre}</strong></div></th>
                    <td><div class="company-actions">
                    {#if editar}
                      <button aria-label={'Modificar ' + row.nombre} disabled={saving || !!updating} onclick={() => openPanel('edit', row)}><Icon nombre="editar" size={17} animado={false} /> <span>Modificar</span></button>
                    {:else if consultar}
                      <button aria-label={'Ver detalles de ' + row.nombre} disabled={saving} onclick={() => openPanel('detail', row)}><span>Ver detalles</span> <Icon nombre="flechaDerecha" size={17} animado={false} /></button>
                    {/if}
                  </div></td>
                    <td><div class="company-status" class:active={row.activa}>
                    {#if cambiar}
                      <button class="company-switch" type="button" role="switch" aria-checked={row.activa} aria-label={'Empresa activa: ' + row.nombre}
                        disabled={busy || saving || !!updating} onclick={() => requestStatus(row)}><span></span></button>
                    {:else}<span class="company-status-dot"></span>{/if}
                    <span>{updating === row.id ? 'Guardando…' : row.activa ? 'Activa' : 'Inactiva'}</span>
                  </div></td>
                  </tr>
                {/each}
              </tbody>
            </table>
          </div>
          <footer class="company-pagination">
            <span>Página {listing.page + 1} · {listing.items.length} {listing.items.length === 1 ? 'empresa' : 'empresas'}</span>
            {#if listing.page || listing.hasNext}
              <div><button disabled={busy || saving || !listing.page || !!updating} onclick={() => load(listing.page - 1)}>Anterior</button>
              <button disabled={busy || saving || !listing.hasNext || !!updating} onclick={() => load(listing.page + 1)}>Siguiente</button></div>
            {/if}
          </footer>
        {:else}
          <div class="company-empty">
            <span class="company-empty-art"><WorkspaceIcon name="companies" size={48} /></span>
            <h2>{filter ? 'Sin empresas con ese estado' : 'Tu directorio empieza aquí'}</h2>
            {#if filter}<button onclick={() => load(0, '')}>Ver todas</button>
            {:else if crear}<button onclick={() => openPanel('create')}>Registrar la primera empresa</button>
            {:else}<p>Aún no hay empresas registradas.</p>{/if}
          </div>
        {/if}
      {:else}
        <div class="company-empty"><p>Tu rol no tiene acceso al directorio de empresas.</p></div>
      {/if}
    </div>

    <dialog class="company-panel" aria-labelledby="company-panel-title" bind:this={drawer}
      oncancel={(event) => { event.preventDefault(); closePanel(); }}
      onclick={(event) => { if (event.target === drawer) closePanel(); }}>
      {#if panel}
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
          {#if panel !== 'detail'}
            <form onsubmit={save}>
              <label for="company-name">Nombre de la empresa</label>
              <input id="company-name" bind:value={name} required maxlength="160" placeholder="Ej. Mercado del Centro" disabled={saving} />
              <footer><button type="button" disabled={saving} onclick={closePanel}>Cancelar</button>
              <button class="admin-primary" disabled={saving || busy || !!updating || !name.trim() || name.trim() === company?.nombre}>{saving ? 'Guardando…' : panel === 'create' ? 'Registrar empresa' : 'Guardar cambios'}</button></footer>
            </form>
          {/if}
          {#if detailLoading}<Spinner size={29} mensaje="Cargando detalles…" />
          {:else if consultar && company && 'createdAt' in company}
            <dl><div><dt>Registrada</dt><dd>{date.format(new Date(company.createdAt))}</dd></div>
            <div><dt>Última actualización</dt><dd>{date.format(new Date(company.updatedAt))}</dd></div></dl>
          {/if}
        </div>
      {/if}
    </dialog>
  </div>
  <dialog class="company-confirm" aria-labelledby="company-confirm-title" aria-describedby="company-confirm-copy" bind:this={confirmation} onclose={() => { if (!confirmation.open) pendingStatus = undefined; }}>
    {#if pendingStatus}
      <div class="company-confirm-body">
        <span class="company-confirm-icon"><WorkspaceIcon name="companies" size={25} /></span>
        <h2 id="company-confirm-title">{pendingStatus.activa ? 'Desactivar empresa' : 'Activar empresa'}</h2>
        <p id="company-confirm-copy"><strong>{pendingStatus.nombre}</strong> quedará {pendingStatus.activa ? 'inactiva' : 'activa'}.</p>
        <footer>
          <button type="button" onclick={() => confirmation.close()}>Cancelar</button>
          <button type="button" class="admin-primary" class:deactivate={pendingStatus.activa} onclick={confirmStatus}>{pendingStatus.activa ? 'Desactivar' : 'Activar'}</button>
        </footer>
      </div>
    {/if}
  </dialog>
</section>
