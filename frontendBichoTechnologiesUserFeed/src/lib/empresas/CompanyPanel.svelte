<script lang="ts">
  import { onMount } from 'svelte';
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
      if (method === 'POST') nueva = '';
      await load();
    }, success);
  }

  onMount(() => { void perform(() => load(0)); });
</script>

<section aria-labelledby="empresas-title">
  <h2 id="empresas-title">Empresas</h2>
  {#if message}<p role={failed ? 'alert' : 'status'} class:failed>{message}</p>{/if}
  {#if crear}
    <form onsubmit={(e) => { e.preventDefault(); void mutate('', 'POST', { nombre: nueva.trim() }, 'Empresa creada.'); }}>
      <label>Nombre de la empresa <input bind:value={nueva} maxlength="160" required /></label>
      <button class="primary" disabled={busy || !nueva.trim()}>Crear empresa</button>
    </form>
  {/if}
  {#if listar}
    <div class="bar">
      <label>Estatus <select bind:value={filter} disabled={busy} onchange={() => perform(() => load(0))}>
        <option value="">Todas</option><option value="true">Activas</option><option value="false">Inactivas</option>
      </select></label>
    </div>
    {#if listado.items.length}
      <ul>
        {#each listado.items as empresa (empresa.id)}
          <li>
            <span><strong>{empresa.nombre}</strong> <small>{empresa.activa ? 'Activa' : 'Inactiva'}</small></span>
            {#if consultar || editar || cambiar}
              <button type="button" disabled={busy} onclick={() => {
                choose(empresa);
                if (consultar) void perform(async () => choose(await sessionRequest<Empresa>(base + '/' + empresa.id)));
              }}>Seleccionar</button>
            {/if}
          </li>
        {/each}
      </ul>
    {:else}<p>No hay empresas con este filtro.</p>{/if}
    <div class="bar">
      <button disabled={busy || listado.page === 0} onclick={() => perform(() => load(listado.page - 1))}>Anterior</button>
      <span>Página {listado.page + 1}</span>
      <button disabled={busy || !listado.hasNext} onclick={() => perform(() => load(listado.page + 1))}>Siguiente</button>
    </div>
  {/if}
  {#if consultar || editar || cambiar}
    <div class="detail">
      <div class="bar">
        <label>ID de la empresa <input value={target} oninput={(e) => setTarget(e.currentTarget.value)} disabled={busy} /></label>
        {#if consultar}
          <button disabled={busy || !validId} onclick={() => perform(async () => choose(await sessionRequest<Empresa>(base + '/' + target.trim())))}>Consultar</button>
        {/if}
      </div>
      {#if selected}
        <p><strong>{selected.nombre}</strong> <small>{selected.activa ? 'Activa' : 'Inactiva'}</small></p>
        {#if consultar && 'updatedAt' in selected}
          <p>Actualizada el {new Date(selected.updatedAt).toLocaleString('es-MX')}</p>
        {/if}
      {/if}
      {#if editar}
        <form onsubmit={(e) => { e.preventDefault(); void mutate('/' + target.trim(), 'PUT', { nombre: nombre.trim() }, 'Empresa actualizada.'); }}>
          <label>Nombre <input bind:value={nombre} maxlength="160" required /></label>
          <button disabled={busy || !validId || !nombre.trim()}>Guardar nombre</button>
        </form>
      {/if}
      {#if cambiar}
        <div class="bar">
          {#if selected?.activa !== true}<button disabled={busy || !validId} onclick={() => mutate('/' + target.trim() + '/estatus', 'PATCH', { activa: true }, 'Empresa activada.')}>Activar empresa</button>{/if}
          {#if selected?.activa !== false}<button disabled={busy || !validId} onclick={() => mutate('/' + target.trim() + '/estatus', 'PATCH', { activa: false }, 'Empresa desactivada.')}>Desactivar empresa</button>{/if}
        </div>
      {/if}
    </div>
  {/if}
</section>

<style>
  section { display: grid; gap: 10px; }
  h2, p { margin: 0; }
  form, .bar, li { display: flex; flex-wrap: wrap; gap: 8px; align-items: end; }
  label { display: grid; gap: 3px; }
  input, select, button { min-height: 38px; border: 1px solid var(--border-subtle); border-radius: 6px; background: var(--bg-main); color: var(--text-main); padding: 5px 10px; font-size: .95rem; }
  button { cursor: pointer; }
  button:disabled { opacity: .5; cursor: default; }
  .primary { background: var(--accent-mint); color: var(--bg-sunken); }
  ul { list-style: none; padding: 0; margin: 0; }
  li { justify-content: space-between; align-items: center; padding: 7px 0; border-bottom: 1px solid var(--border-subtle); }
  small { margin-left: 5px; color: var(--text-muted); }
  .detail { display: grid; gap: 8px; padding: 10px; border: 1px solid var(--border-subtle); border-radius: 8px; }
  .failed { color: var(--alert-coral); }
</style>
