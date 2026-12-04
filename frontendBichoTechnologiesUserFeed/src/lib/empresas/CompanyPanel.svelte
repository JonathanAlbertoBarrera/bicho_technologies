<script lang="ts">
  import { onMount } from 'svelte';
  import { focusEditor } from '../auth/focusEditor';
  import Icon from '../common/components/Icono.svelte';
  import Spinner from '../common/components/BichoSpinner.svelte';
  import { AuthError, sessionRequest } from '../auth/client';

  let { grants }: { grants: string[] } = $props();
  interface EmpresaSummary { id: string; nombre: string; activa: boolean }
  interface Empresa extends EmpresaSummary { createdAt: string; updatedAt: string }
  interface Lista { items: EmpresaSummary[]; page: number; hasNext: boolean }
  const base = '/api/empresas';
  const listar = $derived(grants.includes('EMPRESA_LISTAR'));
  const consultar = $derived(grants.includes('EMPRESA_CONSULTAR'));
  const crear = $derived(grants.includes('EMPRESA_CREAR'));
  const editar = $derived(grants.includes('EMPRESA_EDITAR'));
  const cambiar = $derived(grants.includes('EMPRESA_CAMBIAR_ESTATUS'));

  let listado = $state<Lista>({ items: [], page: 0, hasNext: false });
  let filter = $state('');
  let showCreate = $state(false);
  let showDetail = $state(false);
  let loaded = $state(false);
  let nueva = $state('');
  let target = $state('');
  let selected = $state<EmpresaSummary | Empresa | null>(null);
  let nombre = $state('');
  let busy = $state(false);
  let message = $state('');
  let failed = $state(false);
  const validId = $derived(/^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i.test(target.trim()));

  async function perform(action: () => Promise<void>, success = '') {
    if (busy) return;
    busy = true;
    message = '';
    failed = false;
    try {
      await action();
      message = success;
    } catch (error) {
      failed = true;
      message = error instanceof AuthError ? error.message : 'No se pudo conectar con la API.';
    } finally {
      busy = false;
    }
  }

  async function load(page = listado.page) {
    if (!listar) return;
    const params = new URLSearchParams({ page: String(page) });
    if (filter) params.set('activa', filter);
    listado = await sessionRequest<Lista>(base + '?' + params);
    if (listado.page > 0 && listado.items.length === 0 && !listado.hasNext) await load(listado.page - 1);
  }

  function choose(empresa: EmpresaSummary | Empresa) {
    selected = empresa;
    target = empresa.id;
    nombre = empresa.nombre;
  }

  function setTarget(value: string) {
    target = value;
    selected = null;
    nombre = '';
  }

  async function mutate(path: string, method: string, body: object, success: string) {
    await perform(async () => {
      choose(await sessionRequest<Empresa>(base + path, method, body));
      if (method === 'POST') { nueva = ''; showCreate = false; }
      await load();
    }, success);
  }

  onMount(() => { void perform(async () => { await load(0); loaded = true; }); });
</script>

<section aria-labelledby="empresas-title">
  <header class="admin-hero company-hero">
    <div class="admin-emblem"><Icon nombre="retail" size={30} /></div>
    <div><h1 id="empresas-title">Empresas</h1><p>Consulta el directorio y administra las empresas registradas.</p></div>
    {#if crear}
      <button class="admin-primary hero-action" disabled={busy} onclick={() => { showDetail = false; showCreate = !showCreate; }} aria-expanded={showCreate}>
        <Icon nombre="agregar" size={19} /> Nueva empresa
      </button>
    {/if}
  </header>

  {#if message}<p class="admin-feedback" class:failed role={failed ? 'alert' : 'status'}>{message}</p>{/if}
  {#if showCreate && crear}
    <form class="admin-editor" use:focusEditor onsubmit={(e) => { e.preventDefault(); void mutate('', 'POST', { nombre: nueva.trim() }, 'Empresa creada.'); }}>
      <div class="admin-toolbar"><h2 tabindex="-1">Nueva empresa</h2><button type="button" disabled={busy} onclick={() => showCreate = false}>Cerrar</button></div>
      <label>Nombre de la empresa <input bind:value={nueva} maxlength="160" required /></label>
      <button class="admin-primary" disabled={busy || !nueva.trim()}>Crear empresa</button>
    </form>
  {/if}

  {#if listar || consultar || editar || cambiar}
    <div class="admin-directory" aria-busy={busy}>
      <div class="admin-toolbar">
        <h2>{listar ? 'Directorio' : 'Gestionar empresa'}</h2>
        {#if listar}
          <label class="admin-inline">Estatus <select bind:value={filter} disabled={busy} onchange={() => perform(async () => { showDetail = false; await load(0); loaded = true; })}>
            <option value="">Todas</option><option value="true">Activas</option><option value="false">Inactivas</option>
          </select></label>
        {/if}
        {#if consultar || editar || cambiar}
          <button disabled={busy} aria-expanded={showDetail} onclick={() => { showCreate = false; setTarget(''); showDetail = !showDetail; }}>
            {showDetail ? 'Cerrar ficha' : 'Abrir por ID'}
          </button>
        {/if}
      </div>

      {#if showDetail && (consultar || editar || cambiar)}
        <div class="admin-editor" use:focusEditor>
          <div class="admin-toolbar">
            <div><h2 tabindex="-1">{selected?.nombre ?? 'Ficha de empresa'}</h2>
            {#if selected && 'updatedAt' in selected}<small>Actualizada el {new Date(selected.updatedAt).toLocaleString('es-MX')}</small>{/if}</div>
            {#if selected}<span class="admin-pill" class:on={selected.activa}>{selected.activa ? 'Activa' : 'Inactiva'}</span>{/if}
          </div>
          {#if !selected}
            <div class="admin-toolbar">
              <label>ID de la empresa <input value={target} oninput={(e) => setTarget(e.currentTarget.value)} disabled={busy} /></label>
              {#if consultar}<button disabled={busy || !validId} onclick={() => perform(async () => choose(await sessionRequest<Empresa>(base + '/' + target.trim())))}>Consultar</button>{/if}
            </div>
          {/if}
          {#if editar}
            <form class="admin-inline" onsubmit={(e) => { e.preventDefault(); void mutate('/' + target.trim(), 'PUT', { nombre: nombre.trim() }, 'Empresa actualizada.'); }}>
              <label>Nombre <input bind:value={nombre} maxlength="160" required /></label>
              <button class="admin-primary" disabled={busy || !validId || !nombre.trim() || nombre.trim() === selected?.nombre}>Guardar nombre</button>
            </form>
          {/if}
          {#if cambiar}
            <div class="admin-inline">
              {#if selected?.activa !== true}<button disabled={busy || !validId} onclick={() => mutate('/' + target.trim() + '/estatus', 'PATCH', { activa: true }, 'Empresa activada.')}>Activar empresa</button>{/if}
              {#if selected?.activa !== false}<button class="admin-warning" disabled={busy || !validId} onclick={() => mutate('/' + target.trim() + '/estatus', 'PATCH', { activa: false }, 'Empresa desactivada.')}>Desactivar empresa</button>{/if}
            </div>
          {/if}
        </div>
      {/if}

      {#if listar}
        {#if !loaded && busy}
          <Spinner size={52} mensaje="Cargando empresas…" />
        {:else if !loaded}
          <div class="admin-empty"><button onclick={() => perform(async () => { await load(0); loaded = true; })}>Volver a intentar</button></div>
        {:else}
          <div class="admin-list">
            {#each listado.items as empresa (empresa.id)}
              <div class="admin-row">
                <span class="admin-avatar"><Icon nombre="retail" size={20} /></span>
                <strong class="admin-row-name">{empresa.nombre}</strong>
                <span class="admin-pill" class:on={empresa.activa}>{empresa.activa ? 'Activa' : 'Inactiva'}</span>
                {#if consultar || editar || cambiar}
                  <button type="button" disabled={busy} aria-label={'Abrir ficha de ' + empresa.nombre} onclick={() => {
                    choose(empresa);
                    showCreate = false;
                    showDetail = true;
                    if (consultar) void perform(async () => choose(await sessionRequest<Empresa>(base + '/' + empresa.id)));
                  }}><Icon nombre="flechaDerecha" size={17} /> Abrir ficha</button>
                {/if}
              </div>
            {:else}
              <div class="admin-empty"><Icon nombre="retail" size={35} /><p>{filter ? 'No hay empresas con ese estatus.' : 'Aún no hay empresas registradas.'}</p></div>
            {/each}
          </div>
          <div class="admin-pager">
            <span>Página {listado.page + 1} · {listado.items.length} empresas</span>
            <div><button disabled={busy || listado.page === 0} onclick={() => perform(() => load(listado.page - 1))}>Anterior</button>
            <button disabled={busy || !listado.hasNext} onclick={() => perform(() => load(listado.page + 1))}>Siguiente</button></div>
          </div>
        {/if}
      {/if}
    </div>
  {/if}
</section>
