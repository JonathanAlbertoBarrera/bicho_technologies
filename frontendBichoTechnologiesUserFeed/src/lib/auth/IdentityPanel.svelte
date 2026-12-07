<script lang="ts">
  import { onMount } from 'svelte';
  import { sessionRequest, AuthError, type Profile } from './client';
  import DirectoryTable from '../common/components/DirectoryTable.svelte';
  import PageNavigation from '../common/components/PageNavigation.svelte';
  import AccesosEmpresariales from '../catalogo/AccesosEmpresariales.svelte';
  import type { VinculoEmpresa } from '../catalogo/catalogo';
  import WorkspaceModal from './WorkspaceModal.svelte';
  import WorkspaceSearch from './WorkspaceSearch.svelte';
  import PermissionGroups from './PermissionGroups.svelte';
  import Spinner from '../common/components/BichoSpinner.svelte';
  import { focusEditor } from './focusEditor';
  import Icon from '../common/components/Icono.svelte';

  interface Role { name: string; permissions: string[]; builtIn: boolean }
  interface UserPage { items: Profile[]; page: number; hasNext: boolean; totalPages: number }
  const tabs = ['Usuarios', 'Roles', 'Permisos'] as const;
  const admin = 'USER_ADMINISTRADORJ';
  const codePattern = '[A-Z][A-Z0-9_]{2,59}';
  let tab = $state<typeof tabs[number]>('Usuarios');
  let users = $state<UserPage>({ items: [], page: 0, hasNext: false, totalPages: 0 });
  let rolePage = $state(0);
  const rolesPerPage = 25;
  let roles = $state<Role[]>([]);
  let permissions = $state<string[]>([]);
  let search = $state('');
  let catalogQuery = $state('');
  let assignmentDraft = $state('');
  let applied = $state('');
  let assignmentSearch = $state('');
  let busy = $state(false);
  let loaded = $state(false);
  let failed = $state(false);
  let message = $state('');
  let creating = $state(false);
  let selected = $state('');
  let name = $state('');
  let companyAccess = $state<VinculoEmpresa[]>([]);
  let accessLoading = $state(false);
  let accessError = $state('');
  let credential = $state<{ email: string; password: string }>();
  let copied = $state(false);
  let accessVersion = 0;
  let assigned = $state<string[]>([]);
  const companyRole = $derived(assigned.includes('USER_EMPRESA'));
  let accessValid = $state(false);
  let enabled = $state(true);
  const selectedUser = $derived(users.items.find((user) => user.id === selected));
  const selectedRole = $derived(roles.find((role) => role.name === selected));
  const includes = (value: string, query: string) => value.toLowerCase().includes(query.trim().toLowerCase());
  const visibleRoles = $derived(roles.filter((role) => includes(role.name, catalogQuery)));
  const pagedRoles = $derived(visibleRoles.slice(rolePage * rolesPerPage, (rolePage + 1) * rolesPerPage));
  const roleOptions = $derived(roles.filter((role) => includes(role.name, assignmentSearch)));

  function request<T>(path: string, method?: string, data?: object) {
    return sessionRequest<T>('/api/admin' + path, method, data);
  }

  async function loadUsers(page = 0, email = applied) {
    users = await request<UserPage>('/users/search?' + new URLSearchParams({ page: String(page), email }));
    applied = email;
  }

  async function load() {
    await Promise.all([loadUsers(users.page), request<Role[]>('/roles').then((data) => roles = data),
      request<string[]>('/permissions').then((data) => permissions = data)]);
    loaded = true;
  }

  async function perform(action: () => Promise<unknown>, success = '') {
    if (busy) return;
    busy = true;
    failed = false;
    message = '';
    try { await action(); message = success; }
    catch (error) {
      failed = true;
      message = error instanceof AuthError ? error.message : 'No se pudo conectar con la API.';
    } finally { busy = false; }
  }

  function toggleAssignment(code: string, checked: boolean) {
    assigned = checked ? [...assigned, code] : assigned.filter((item) => item !== code);
  }

  function closeEditor() {
    creating = false;
    selected = '';
    name = '';
    companyAccess = [];
    accessValid = false;
    accessError = '';
    accessLoading = false;
    ++accessVersion;
    assignmentSearch = '';
    assignmentDraft = '';
    assigned = [];
  }

  function switchTab(next: typeof tab) {
    if (tab === next) return;
    closeEditor();
    tab = next;
    catalogQuery = '';
    rolePage = 0;
    search = next === 'Usuarios' ? applied : '';
  }

  function searchDirectory(query: string) {
    if (tab === 'Usuarios') {
      closeEditor();
      void perform(() => loadUsers(0, query));
    } else {
      closeEditor();
      rolePage = 0;
      catalogQuery = query;
    }
  }

  function startCreation() {
    closeEditor();
    message = '';
    failed = false;
    creating = true;
    assigned = ['USER_ENCUESTADO'];
  }

  async function editUser(user: Profile) {
    closeEditor();
    selected = user.id;
    assigned = [...user.roles];
    enabled = user.enabled;
    if (!user.roles.includes('USER_EMPRESA')) return;
    const version = ++accessVersion;
    accessLoading = true;
    try {
      const rows = await request<VinculoEmpresa[]>('/users/' + user.id + '/empresas');
      if (version === accessVersion) companyAccess = rows;
    } catch (error) {
      if (version === accessVersion) accessError = error instanceof AuthError ? error.message : 'No se pudieron cargar los accesos.';
    } finally {
      if (version === accessVersion) accessLoading = false;
    }
  }

  function editRole(role: Role) {
    closeEditor();
    selected = role.name;
    assigned = [...role.permissions];
  }

  function save(event: SubmitEvent) {
    event.preventDefault();
    if (tab === 'Usuarios' && companyRole && (!accessValid || !companyAccess.length || accessLoading || accessError)) return;
    const empresas = companyRole ? companyAccess.map(({ empresaId, sucursalId }) => ({ empresaId, sucursalId })) : [];
    const operation = tab === 'Usuarios'
      ? creating ? ['/users', 'POST', { email: name, roles: assigned, empresas }] as const
        : ['/users/' + selected, 'PUT', { roles: assigned, enabled, empresas }] as const
      : creating ? [tab === 'Roles' ? '/roles' : '/permissions', 'POST', { name }] as const
        : ['/roles/' + selected, 'PUT', { permissions: assigned }] as const;
    void perform(async () => {
      if (creating && tab === 'Usuarios') {
        const result = await request<{ perfil: Profile; password: string | null; correoEnviado: boolean }>(operation[0], operation[1], operation[2]);
        if (result.password) {
          copied = false;
          credential = { email: result.perfil.email, password: result.password };
        }
      } else await request(operation[0], operation[1], operation[2]);
      closeEditor();
      await load();
    }, 'Cambios guardados.');
  }

  onMount(() => { void perform(load); });
</script>

<section aria-labelledby="identity-title">
  <header class="workspace-heading">
    <div><h1 id="identity-title">Gestión de permisos</h1><p>Usuarios, roles y permisos del sistema.</p></div>
  </header>

  <nav class="admin-tabs" aria-label="Gestión de permisos">
    {#each tabs as item}
      <button aria-current={tab === item ? 'page' : undefined} disabled={busy} onclick={() => switchTab(item)}>{item}</button>
    {/each}
  </nav>

  {#if message && !creating}<p class="admin-feedback" class:failed role={failed ? 'alert' : 'status'}>{message}</p>{/if}
  {#if !loaded}
    {#if busy}<Spinner size={52} mensaje="Cargando gestión de permisos…" />
    {:else}<button onclick={() => perform(load)}>Volver a intentar</button>{/if}
  {:else}
    <div class="identity-workbench" class:editing={!!selected && selectedRole?.name !== admin}>
    <div class="admin-directory" aria-busy={busy}>
      <div class="admin-toolbar">
        <WorkspaceSearch bind:value={search} label={tab === 'Usuarios' ? 'Buscar por correo' : 'Buscar ' + tab.toLowerCase()} {busy} onsearch={searchDirectory} />
        <button class="admin-primary" disabled={busy} onclick={startCreation}>
          <Icon nombre="agregar" size={18} /> {tab === 'Usuarios' ? 'Nuevo usuario' : tab === 'Roles' ? 'Nuevo rol' : 'Nuevo permiso'}
        </button>
      </div>

      {#if tab === 'Usuarios'}
        {#if users.items.length}
          <DirectoryTable label="Usuarios" rows={users.items} key={(user) => user.id} {selected}
            columns={[{ label: 'Cuenta' }, { label: 'Acciones', size: 'action' }, { label: 'Estado', size: 'state' }]}>
            {#snippet cells(user)}
              <th scope="row"><div class="identity-record"><strong>{user.email}</strong><small>{user.roles.map((role) => role.replace(/^USER_/, '').toLowerCase().replaceAll('_', ' ')).join(' · ')}</small></div></th>
              <td><button class="directory-action" disabled={busy} aria-label={'Gestionar cuenta de ' + user.email} onclick={() => editUser(user)}>Gestionar</button></td>
              <td><span class="admin-pill" class:on={user.enabled}>{user.enabled ? 'Activo' : 'Inactivo'}</span></td>
            {/snippet}
          </DirectoryTable>
        {:else}<p class="admin-empty">{applied ? 'No hay cuentas para ese correo.' : 'Todavía no hay cuentas.'}</p>{/if}
        <PageNavigation page={users.page} totalPages={users.totalPages} {busy} onpage={(page) => { closeEditor(); void perform(() => loadUsers(page)); }} />
      {:else if tab === 'Roles'}
        {#if pagedRoles.length}
          <DirectoryTable label="Roles" rows={pagedRoles} key={(role) => role.name} {selected}
            columns={[{ label: 'Rol' }, { label: 'Acciones', size: 'action' }, { label: 'Permisos', size: 'state' }]}>
            {#snippet cells(role)}
              <th scope="row"><div class="identity-record"><strong>{role.name}</strong><small>{role.builtIn ? 'Del sistema' : 'Personalizado'}</small></div></th>
              <td><button class="directory-action" disabled={busy} aria-label={'Ver permisos de ' + role.name} onclick={() => editRole(role)}>{role.name === admin ? 'Consultar' : 'Asignar'}</button></td>
              <td>{role.permissions.length}</td>
            {/snippet}
          </DirectoryTable>
        {:else}<p class="admin-empty">No hay roles con ese filtro.</p>{/if}
        <PageNavigation page={rolePage} totalPages={Math.ceil(visibleRoles.length / rolesPerPage)} {busy} onpage={(page) => { closeEditor(); rolePage = page; }} />
      {:else}
        <PermissionGroups codes={permissions} query={catalogQuery} />
      {/if}
    </div>
    {#if selected && selectedRole?.name !== admin}
        <form class="admin-editor identity-editor" use:focusEditor onsubmit={save}>
          <div class="admin-toolbar">
            <h2 tabindex="-1">{selectedUser?.email ?? selectedRole?.name}</h2>
            <button type="button" disabled={busy} onclick={closeEditor}>Cerrar</button>
          </div>
          {@render editorFields()}
          {#if selectedRole?.name !== admin}<button class="admin-primary" disabled={busy || (tab === 'Usuarios' && (!assigned.length || (companyRole && (!companyAccess.length || accessLoading || !!accessError))))}>Guardar</button>{/if}
        </form>
      {/if}
    </div>
  {/if}
</section>

{#snippet editorFields()}
          {#if creating}
            {#if tab === 'Usuarios'}
              <label><span>Correo <span class="required-mark" aria-hidden="true">*</span></span><input type="email" bind:value={name} required maxlength="254" /></label>
              <small>El sistema generará la contraseña inicial.</small>
            {:else}
              <label><span>Código <span class="required-mark" aria-hidden="true">*</span></span><input bind:value={name} placeholder={tab === 'Roles' ? 'USER_SUPERVISOR' : 'VER_REPORTES'} pattern={codePattern} maxlength="59" required /></label>
            {/if}
          {/if}
          {#if tab === 'Usuarios' || selectedRole}
            <fieldset>
              <legend>{tab === 'Usuarios' ? 'Roles' : 'Permisos'}{#if tab === 'Usuarios'} <span class="required-mark" aria-hidden="true">*</span>{/if} · {assigned.length} asignados</legend>
              <div class="workspace-search"><input type="search" aria-label="Buscar asignaciones" placeholder="Buscar asignaciones" bind:value={assignmentDraft} onkeydown={(event) => { if (event.key === 'Enter') { event.preventDefault(); assignmentSearch = assignmentDraft.trim(); } }} /><button type="button" onclick={() => assignmentSearch = assignmentDraft.trim()}>Buscar</button></div>
              {#if tab === 'Usuarios'}
                <div class="admin-options">
                  {#each roleOptions as role (role.name)}
                    <label><input type="checkbox" checked={assigned.includes(role.name)} onchange={(event) => toggleAssignment(role.name, event.currentTarget.checked)} disabled={role.name === admin && selectedUser?.roles.includes(admin)} /> {role.name}</label>
                  {:else}<p>Sin coincidencias.</p>{/each}
                </div>
              {:else if selectedRole?.name === admin}
                <PermissionGroups codes={assigned} query={assignmentSearch} />
              {:else}
                <PermissionGroups codes={permissions.filter((code) => code !== 'GESTIONAR_IDENTIDAD')} query={assignmentSearch} {assigned} toggle={toggleAssignment} />
              {/if}
            </fieldset>
          {/if}
          {#if tab === 'Usuarios' && companyRole}
            {#if accessLoading}<p role="status">Cargando accesos empresariales…</p>
            {:else if accessError}
              <p class="admin-feedback failed" role="alert">{accessError}</p>
              {#if selectedUser}<button type="button" onclick={() => selectedUser && editUser(selectedUser)}>Reintentar</button>{/if}
            {:else}<AccesosEmpresariales bind:value={companyAccess} bind:valid={accessValid} />{/if}
          {/if}
          {#if selectedUser}<label class="admin-check"><input type="checkbox" bind:checked={enabled} disabled={selectedUser.roles.includes(admin)} /> Cuenta activa</label>{/if}

{/snippet}

<WorkspaceModal open={creating} title={tab === 'Usuarios' ? 'Nuevo usuario' : tab === 'Roles' ? 'Nuevo rol' : 'Nuevo permiso'} {busy} onclose={closeEditor}>
  <form class="workspace-modal-form" onsubmit={save}>
    {#if failed && message}<p class="admin-feedback failed" role="alert">{message}</p>{/if}
    {@render editorFields()}
    <footer><button type="button" disabled={busy} onclick={closeEditor}>Cancelar</button>
    <button class="admin-primary" disabled={busy || (tab === 'Usuarios' && (!assigned.length || (companyRole && (!companyAccess.length || accessLoading || !!accessError))))}>{busy ? 'Guardando…' : 'Crear ' + (tab === 'Usuarios' ? 'usuario' : tab === 'Roles' ? 'rol' : 'permiso')}</button></footer>
  </form>
</WorkspaceModal>

<WorkspaceModal open={selectedRole?.name === admin} title="Permisos de administrador" onclose={closeEditor}>
  <WorkspaceSearch bind:value={assignmentDraft} label="Buscar permisos" onsearch={(query) => assignmentSearch = query} />
  <PermissionGroups codes={assigned} query={assignmentSearch} />
</WorkspaceModal>

<WorkspaceModal open={!!credential} title="Contraseña inicial" onclose={() => credential = undefined}>
  {#if credential}
    <div class="workspace-modal-form">
      <p>{credential.email}</p>
      <p>Guárdala ahora. Solo se muestra al crear la cuenta.</p>
      <input aria-label="Contraseña inicial generada" value={credential.password} readonly spellcheck={false} />
      <footer>
        <button type="button" onclick={async () => { if (!credential) return; try { await navigator.clipboard.writeText(credential.password); copied = true; } catch { copied = false; } }}>{copied ? 'Copiada' : 'Copiar'}</button>
        <button type="button" class="admin-primary" onclick={() => credential = undefined}>Entendido</button>
      </footer>
    </div>
  {/if}
</WorkspaceModal>
