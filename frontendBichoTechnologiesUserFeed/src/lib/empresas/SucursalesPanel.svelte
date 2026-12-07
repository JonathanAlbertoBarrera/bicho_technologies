<script lang="ts">
  import { onMount } from 'svelte';
  import { sessionRequest, AuthError } from '../auth/client';
  import WorkspaceModal from '../auth/WorkspaceModal.svelte';
  import DirectoryTable from '../common/components/DirectoryTable.svelte';
  import PageNavigation from '../common/components/PageNavigation.svelte';
  import type { Sucursal } from '../catalogo/catalogo';

  let { empresaId, nombre, editar, cambiar, back }: {
    empresaId: string; nombre: string; editar: boolean; cambiar: boolean; back: () => void;
  } = $props();
  const url = $derived('/api/empresas/' + empresaId + '/sucursales');
  let records = $state<Sucursal[]>([]);
  let active = $state(false);
  let editing = $state<Sucursal>();
  let changing = $state<Sucursal>();
  let draft = $state({ nombre: '', pais: '', estado: '', direccion: '' });
  let busy = $state(false);
  let error = $state('');
  let page = $state(0);
  let announcement = $state('');
  const count = $derived(Math.ceil(records.length / 10));

  async function perform(work: () => Promise<void>) {
    if (busy) return;
    busy = true; error = ''; announcement = '';
    try { await work(); }
    catch (e) { error = e instanceof AuthError ? e.message : 'No se pudo conectar con la API.'; }
    finally { busy = false; }
  }

  async function load() {
    records = await sessionRequest<Sucursal[]>(url);
    page = Math.min(page, Math.max(0, Math.ceil(records.length / 10) - 1));
  }

  function open(row?: Sucursal) {
    error = '';
    editing = row;
    draft = row ? { nombre: row.nombre, pais: row.pais, estado: row.estado, direccion: row.direccion ?? '' }
      : { nombre, pais: '', estado: '', direccion: '' };
    active = true;
  }

  function save(event: SubmitEvent) {
    event.preventDefault();
    void perform(async () => {
      const row = await sessionRequest<Sucursal>(editing ? url + '/' + editing.id : url, editing ? 'PUT' : 'POST', draft);
      active = false;
      await load();
      announcement = 'Se guardó ' + row.nombre;
    });
  }

  function setStatus() {
    const row = changing;
    if (!row) return;
    void perform(async () => {
      await sessionRequest(url + '/' + row.id + '/estado', 'PATCH', { activo: !row.activa });
      changing = undefined;
      await load();
      announcement = 'Estado actualizado';
    });
  }

  onMount(() => { void perform(load); });
</script>

<section class="branch-directory" aria-labelledby="branch-title">
  <button class="branch-back" disabled={busy} onclick={back}>← Volver a Empresas y sucursales</button>
  <header class="workspace-heading">
    <div><h1 id="branch-title">Sucursales</h1><p>{nombre}</p></div>
    {#if editar}<button class="admin-primary" disabled={busy} onclick={() => open()}>＋ Nueva sucursal</button>{/if}
  </header>
  {#if announcement}<p class="admin-feedback" role="status">{announcement}</p>{/if}
  {#if error && !active && !changing}<p class="admin-feedback failed" role="alert">{error}</p>{/if}
  {#if busy && !records.length}<p role="status">Cargando sucursales…</p>
  {:else if records.length}
    <DirectoryTable label="Sucursales" rows={records.slice(page * 10, (page + 1) * 10)} key={(row) => row.id}
      columns={[{ label: 'Sucursal y ubicación' }, { label: 'Estado', size: 'state' }, { label: 'Acciones', size: 'wide-action' }]}>
      {#snippet cells(row)}
        <th scope="row"><div class="identity-record"><strong>{row.nombre}</strong><small>{row.estado}, {row.pais}</small>{#if row.direccion}<small>{row.direccion}</small>{/if}</div></th>
        <td><span class="admin-pill" class:on={row.activa}>{row.activa ? 'Activa' : 'Inactiva'}</span></td>
        <td><div class="branch-actions">
          {#if editar}<button class="directory-action" disabled={busy} onclick={() => open(row)}>Modificar</button>{/if}
          {#if cambiar}<button class="directory-action" disabled={busy} onclick={() => { error = ''; changing = row; }}>{row.activa ? 'Desactivar' : 'Reactivar'}</button>{/if}
        </div></td>
      {/snippet}
    </DirectoryTable>
  {:else}<p class="admin-empty">Esta empresa todavía no tiene sucursales.</p>{/if}
  <PageNavigation {page} totalPages={count} {busy} onpage={(next) => page = next} />
</section>

<WorkspaceModal open={active} title={editing ? 'Modificar sucursal' : 'Nueva sucursal'} {busy} onclose={() => active = false}>
  <form class="workspace-modal-form" onsubmit={save}>
    {#if error}<p class="admin-feedback failed" role="alert">{error}</p>{/if}
    <label><span>Nombre <span class="required-mark" aria-hidden="true">*</span></span><input bind:value={draft.nombre} maxlength="160" required /></label>
    <div class="branch-location">
      <label><span>País <span class="required-mark" aria-hidden="true">*</span></span><input bind:value={draft.pais} maxlength="80" required /></label>
      <label><span>Estado o provincia <span class="required-mark" aria-hidden="true">*</span></span><input bind:value={draft.estado} maxlength="100" required /></label>
    </div>
    <label>Dirección (opcional) <input bind:value={draft.direccion} maxlength="250" /></label>
    <footer><button type="button" disabled={busy} onclick={() => active = false}>Cancelar</button><button class="admin-primary" disabled={busy}>Guardar sucursal</button></footer>
  </form>
</WorkspaceModal>

<WorkspaceModal open={!!changing} title="Cambiar estado de la sucursal" {busy} onclose={() => changing = undefined}>
  <div class="workspace-modal-form">
    {#if error}<p class="admin-feedback failed" role="alert">{error}</p>{/if}
    <p>{changing?.nombre} quedará {changing?.activa ? 'inactiva' : 'activa'}.</p>
    <footer><button type="button" disabled={busy} onclick={() => changing = undefined}>Cancelar</button><button class="admin-primary" disabled={busy} onclick={setStatus}>Confirmar</button></footer>
  </div>
</WorkspaceModal>

<style>
  .branch-directory { display: grid; gap: 12px; }
  .branch-back { justify-self: start; }
  .branch-actions { display: flex; gap: 4px; flex-wrap: wrap; align-items: center; }
  .branch-location { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px; }
  input { width: 100%; }
</style>
