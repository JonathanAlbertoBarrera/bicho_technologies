<script lang="ts">
  import { onMount } from 'svelte';
  import { AuthError, sessionRequest } from '../auth/client';
  import WorkspaceIcon from '../auth/WorkspaceIcon.svelte';
  import WorkspaceModal from '../auth/WorkspaceModal.svelte';
  import WorkspaceReceipt from '../auth/WorkspaceReceipt.svelte';
  import StatusSwitch from '../auth/StatusSwitch.svelte';
  import WorkspaceSearch from '../auth/WorkspaceSearch.svelte';
  import DirectoryTable from '../common/components/DirectoryTable.svelte';
  import PageNavigation from '../common/components/PageNavigation.svelte';

  let { grants }: { grants: string[] } = $props();
  const catalogs = [
    { id: 'tipo_establecimiento', name: 'Tipos de establecimiento', description: 'Clasifican a las empresas y a sus sucursales.', icon: 'companies' },
    { id: 'tipo_pregunta', name: 'Tipos de pregunta', description: 'Definen los formatos de respuesta de las encuestas.', icon: 'system-catalogs' },
  ] as const;
  const formats = {
    SELECCION_UNICA: 'Una opción',
    SELECCION_MULTIPLE: 'Varias opciones',
    TEXTO: 'Texto libre',
    NUMERO: 'Número',
    PRECIO: 'Importe monetario',
  };
  type Format = keyof typeof formats;
  type Entry = { id: string; nombre: string; formato: Format | null; activo: boolean };
  type Page = { items: Entry[]; page: number; totalPages: number };
  let catalog = $state<typeof catalogs[number]>(catalogs[0]);
  let result = $state<Page>({ items: [], page: 0, totalPages: 0 });
  let draft = $state('');
  let query = $state('');
  let status = $state('');
  let loading = $state(false);
  let saving = $state(false);
  let issue = $state<{ title: string; message: string; retry?: () => void }>();
  let receipt = $state<{ title: string; name: string }>();
  let editor = $state(false);
  let editing = $state<Entry>();
  let pending = $state<Entry>();
  let nombre = $state('');
  let formato = $state<Format | ''>('');
  let revision = 0;
  const questions = $derived(catalog.id === 'tipo_pregunta');
  const endpoint = $derived('/api/catalogos-sistema/' + catalog.id);
  const canCreate = $derived(grants.includes('CATALOGOS_SISTEMA_CREAR'));
  const canEdit = $derived(grants.includes('CATALOGOS_SISTEMA_EDITAR'));
  const canChange = $derived(grants.includes('CATALOGOS_SISTEMA_CAMBIAR_ESTATUS'));

  function failure(e: unknown) {
    return e instanceof AuthError ? e.message : 'No se pudo conectar con la API.';
  }

  async function load(page = 0) {
    const current = ++revision;
    loading = true;
    issue = undefined;
    const params = new URLSearchParams({ page: String(page) });
    if (query) params.set('nombre', query);
    if (status) params.set('activo', status);
    try {
      const next = await sessionRequest<Page>(endpoint + '?' + params);
      if (current !== revision) return;
      if (page > 0 && !next.items.length) {
        await load(Math.max(0, next.totalPages - 1));
        return;
      }
      result = next;
    } catch (e) {
      if (current === revision) issue = { title: 'No se pudo cargar el catálogo', message: failure(e), retry: () => void load(page) };
    } finally {
      if (current === revision) loading = false;
    }
  }

  function selectCatalog(next: typeof catalog) {
    catalog = next;
    result = { items: [], page: 0, totalPages: 0 };
    draft = query = status = '';
    receipt = undefined;
    void load();
  }

  function openEditor(row?: Entry) {
    editing = row;
    nombre = row?.nombre ?? '';
    formato = row?.formato ?? '';
    receipt = undefined;
    editor = true;
  }

  async function save(event: SubmitEvent) {
    event.preventDefault();
    if (saving || !nombre.trim() || (questions && !formato)) return;
    saving = true;
    receipt = undefined;
    try {
      await sessionRequest(editing ? endpoint + '/' + editing.id : endpoint, editing ? 'PUT' : 'POST',
        { nombre: nombre.trim(), formato: questions ? formato : null });
      receipt = { title: editing ? 'Cambios guardados' : 'Registro creado', name: nombre.trim() };
      editor = false;
      await load(result.page);
    } catch (e) {
      issue = { title: 'No se pudo guardar el registro', message: failure(e) };
    } finally {
      saving = false;
    }
  }

  async function changeStatus() {
    const row = pending;
    if (!row || saving) return;
    saving = true;
    receipt = undefined;
    try {
      await sessionRequest(endpoint + '/' + row.id + '/estado', 'PATCH', { activo: !row.activo });
      receipt = { title: row.activo ? 'Registro desactivado' : 'Registro reactivado', name: row.nombre };
      pending = undefined;
      await load(result.page);
    } catch (e) {
      issue = { title: 'No se pudo cambiar el estado', message: failure(e) };
    } finally {
      saving = false;
    }
  }

  onMount(() => { void load(); });
</script>

<section class="system-catalogs" aria-labelledby="system-catalog-title">
  <header class="workspace-heading"><h1 id="system-catalog-title">Catálogos del sistema</h1></header>
  <nav class="catalog-options" aria-label="Elegir catálogo">
    {#each catalogs as option (option.id)}
      <button type="button" aria-pressed={catalog.id === option.id} disabled={saving} onclick={() => selectCatalog(option)}>
        <span class="catalog-option-icon"><WorkspaceIcon name={option.icon} /></span>
        <span><strong>{option.name}</strong><small>{option.description}</small></span>
        <span class="option-chevron" aria-hidden="true">›</span>
      </button>
    {/each}
  </nav>

  <div class="system-directory">
    <div class="catalog-directory-title">
      <h2>{catalog.name}</h2>
      {#if canCreate}<button class="admin-primary" type="button" disabled={saving} onclick={() => openEditor()}><WorkspaceIcon name="add" size={18} /> Nuevo tipo</button>{/if}
    </div>
    <div class="system-toolbar">
      <WorkspaceSearch bind:value={draft} label="Buscar por nombre" onsearch={(value) => { query = value; void load(); }} />
      <label>Estado <select bind:value={status} onchange={() => void load()}>
        <option value="">Todos</option><option value="true">Activos</option><option value="false">Inactivos</option>
      </select></label>
    </div>
    <div aria-busy={loading}>
        <DirectoryTable label={catalog.name} rows={result.items} key={(row) => row.id}
          columns={[{ label: 'Nombre' }, ...(questions ? [{ label: 'Formato de respuesta' }] : []), { label: 'Acciones', size: 'action' }, { label: 'Estado', size: 'state' }]}>
          {#snippet cells(row)}
            <th scope="row">{row.nombre}</th>
            {#if questions}<td>{row.formato ? formats[row.formato] : '—'}</td>{/if}
            <td><div class="system-actions">
              {#if canEdit}<button class="directory-action" disabled={saving || loading} aria-label={'Modificar ' + row.nombre} onclick={() => openEditor(row)}>Modificar</button>{/if}
              {#if !canEdit}—{/if}
            </div></td>
            <td><div class="system-status">
              {#if canChange}
                <StatusSwitch active={row.activo} label={'Registro activo: ' + row.nombre}
                  disabled={saving || loading} onclick={() => pending = row} />
                <span aria-hidden="true">{row.activo ? 'Activo' : 'Inactivo'}</span>
              {:else}
                <span class="admin-pill" class:on={row.activo}>{row.activo ? 'Activo' : 'Inactivo'}</span>
              {/if}
            </div></td>
          {/snippet}
        </DirectoryTable>
        {#if !result.items.length}<p class="admin-empty" role="status">{loading ? 'Cargando registros…' : 'No hay registros para esta búsqueda.'}</p>{/if}
    </div>
    <PageNavigation page={result.page} totalPages={result.totalPages} busy={loading || saving} onpage={load} />
  </div>
</section>

<WorkspaceModal open={editor} title={editing ? 'Modificar tipo' : 'Nuevo tipo'} busy={saving} onclose={() => editor = false}>
  <form class="workspace-modal-form" onsubmit={save}>
    <label><span>Nombre <span class="required-mark">*</span></span><input bind:value={nombre} maxlength="100" required disabled={saving} /></label>
    {#if questions}
      <label><span>Formato de respuesta <span class="required-mark">*</span></span>
        <select bind:value={formato} required disabled={saving}>
          <option value="" disabled>Selecciona un formato</option>
          {#each Object.entries(formats) as [value, label] (value)}<option {value}>{label}</option>{/each}
        </select>
      </label>
    {/if}
    <footer><button type="button" disabled={saving} onclick={() => editor = false}>Cancelar</button>
      <button class="admin-primary" disabled={saving || !nombre.trim() || (questions && !formato)}>{saving ? 'Guardando…' : 'Guardar'}</button>
    </footer>
  </form>
</WorkspaceModal>

<WorkspaceModal open={!!pending} title={pending?.activo ? 'Desactivar tipo' : 'Reactivar tipo'} busy={saving} onclose={() => pending = undefined}>
  {#if pending}
    <div class="workspace-modal-form">
      <p><strong>{pending.nombre}</strong> {pending.activo ? 'ya no estará disponible en nuevas selecciones.' : 'volverá a estar disponible para nuevas selecciones.'}</p>
      <footer><button type="button" disabled={saving} onclick={() => pending = undefined}>Cancelar</button>
        <button type="button" class="admin-primary" disabled={saving} onclick={changeStatus}>{pending.activo ? 'Desactivar' : 'Reactivar'}</button></footer>
    </div>
  {/if}
</WorkspaceModal>

<WorkspaceModal open={!!issue} title={issue?.title ?? 'Error'} onclose={() => issue = undefined}>
  {#if issue}
    <div class="workspace-modal-form">
      <p class="admin-feedback failed" role="alert">{issue.message}</p>
      <footer>
        <button type="button" class:admin-primary={!issue.retry} onclick={() => issue = undefined}>Entendido</button>
        {#if issue.retry}<button type="button" class="admin-primary" onclick={issue.retry}>Reintentar</button>{/if}
      </footer>
    </div>
  {/if}
</WorkspaceModal>

<WorkspaceReceipt {receipt} onclose={() => receipt = undefined} />

<style>
  .system-status { display: flex; gap: 6px; align-items: center; }
  @media (width < 620px) { .system-status > span[aria-hidden] { display: none; } }
  .system-catalogs, .system-directory { display: grid; gap: 18px; min-width: 0; }
  .system-directory { padding-block-start: 12px; }
  .catalog-options { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
  .catalog-options button {
    display: grid; grid-template-columns: auto minmax(0, 1fr) auto; align-items: center; gap: 12px;
    padding: 14px; text-align: left; background: var(--admin-surface);
  }
  .catalog-options button[aria-pressed='true'] { border-color: var(--admin-accent); background: var(--admin-selected); }
  .catalog-options strong, .catalog-options small { display: block; }
  .catalog-options small { margin-top: 3px; color: var(--admin-muted); }
  .catalog-option-icon { display: grid; place-items: center; border-radius: 10px; width: 42px; height: 42px; background: var(--admin-deep); color: var(--admin-accent); }
  .option-chevron { font-size: 1.4rem; color: var(--admin-accent); }
  .catalog-directory-title, .system-toolbar, .system-actions {
    display: flex; flex-wrap: wrap; gap: 10px; align-items: center; justify-content: space-between;
  }
  .catalog-directory-title h2 { margin: 0; font-size: 1.4rem; }
  .catalog-directory-title button { display: inline-flex; align-items: center; gap: 4px; }
  .system-toolbar label { display: inline-flex; align-items: center; gap: 8px; }
  .system-actions { justify-content: flex-start; column-gap: 5px; }
  @media (width < 600px) { .catalog-options { grid-template-columns: minmax(0, 1fr); } }
</style>
