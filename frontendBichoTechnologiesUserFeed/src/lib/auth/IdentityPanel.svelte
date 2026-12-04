<script lang="ts">
  import { onMount } from 'svelte';
  import { sessionRequest, AuthError, type Profile } from './client';
  import Spinner from '../common/components/BichoSpinner.svelte';
  import { focusEditor } from './focusEditor';
  import Icon from '../common/components/Icono.svelte';

  interface Role { name: string; permissions: string[]; builtIn: boolean }
  interface UserPage { items: Profile[]; page: number; hasNext: boolean }
  const tabs = ['Usuarios', 'Roles', 'Permisos'] as const;
  const admin = 'USER_ADMINISTRADORJ';
  const codePattern = '[A-Z][A-Z0-9_]{2,59}';
  let tab = $state<typeof tabs[number]>('Usuarios');
  let users = $state<UserPage>({ items: [], page: 0, hasNext: false });
  let roles = $state<Role[]>([]);
  let permissions = $state<string[]>([]);
  let search = $state('');
  let applied = $state('');
  let assignmentSearch = $state('');
  let busy = $state(false);
  let loaded = $state(false);
  let failed = $state(false);
  let message = $state('');
  let creating = $state(false);
  let selected = $state('');
  let name = $state('');
  let password = $state('');
  let assigned = $state<string[]>([]);
  let enabled = $state(true);
  const selectedUser = $derived(users.items.find((user) => user.id === selected));
  const selectedRole = $derived(roles.find((role) => role.name === selected));
  const includes = (value: string, query: string) => value.toLowerCase().includes(query.trim().toLowerCase());
  const catalog = $derived(permissions.filter((permission) => includes(permission, search)));
  const visibleRoles = $derived(roles.filter((role) => includes(role.name, search)));
  const roleOptions = $derived(roles.filter((role) => includes(role.name, assignmentSearch)));
  const permissionOptions = $derived(permissions.filter((permission) =>
    permission !== 'GESTIONAR_IDENTIDAD' && includes(permission, assignmentSearch)));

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
    password = '';
    assignmentSearch = '';
    assigned = [];
  }

  function switchTab(next: typeof tab) {
    if (tab === next) return;
    closeEditor();
    tab = next;
    search = next === 'Usuarios' ? applied : '';
  }

  function editUser(user: Profile) {
    closeEditor();
    selected = user.id;
    assigned = [...user.roles];
    enabled = user.enabled;
  }

  function editRole(role: Role) {
    closeEditor();
    selected = role.name;
    assigned = [...role.permissions];
  }

  function save(event: SubmitEvent) {
    event.preventDefault();
    const operation = tab === 'Usuarios'
      ? creating ? ['/users', 'POST', { email: name, password, roles: assigned }] as const
        : ['/users/' + selected, 'PUT', { roles: assigned, enabled }] as const
      : creating ? [tab === 'Roles' ? '/roles' : '/permissions', 'POST', { name }] as const
        : ['/roles/' + selected, 'PUT', { permissions: assigned }] as const;
    void perform(async () => {
      await request(operation[0], operation[1], operation[2]);
      closeEditor();
      await load();
    }, 'Cambios guardados.');
  }

  onMount(() => { void perform(load); });
</script>

<section aria-labelledby="access-title">
  <header class="admin-hero access-hero">
    <div class="admin-emblem"><Icon nombre="config" size={30} /></div>
    <div><h1 id="access-title">Gestión de permisos</h1><p>Administra cuentas, asigna roles y consulta el catálogo de permisos.</p></div>
  </header>

  <nav class="admin-tabs" aria-label="Gestión de permisos">
    {#each tabs as item}
      <button aria-current={tab === item ? 'page' : undefined} disabled={busy} onclick={() => switchTab(item)}>{item}</button>
    {/each}
  </nav>

  {#if message}<p class="admin-feedback" class:failed role={failed ? 'alert' : 'status'}>{message}</p>{/if}
  {#if !loaded}
    {#if busy}<Spinner size={52} mensaje="Cargando gestión de permisos…" />
    {:else}<button onclick={() => perform(load)}>Volver a intentar</button>{/if}
  {:else}
    <div class="admin-directory" aria-busy={busy}>
      <div class="admin-toolbar">
        <form class="admin-search" onsubmit={(event) => { event.preventDefault(); if (tab === 'Usuarios') { closeEditor(); void perform(() => loadUsers(0, search.trim())); } }}>
          <Icon nombre="buscar" size={19} />
          <input aria-label={tab === 'Usuarios' ? 'Buscar por correo' : 'Filtrar ' + tab.toLowerCase()} placeholder={tab === 'Usuarios' ? 'Buscar por correo' : 'Filtrar ' + tab.toLowerCase()} bind:value={search} maxlength="254" type="search" />
          {#if tab === 'Usuarios'}<button disabled={busy}>Buscar</button>{/if}
        </form>
        <button class="admin-primary" disabled={busy} onclick={() => { closeEditor(); creating = true; assigned = ['USER_ENCUESTADO']; }}>
          <Icon nombre="agregar" size={18} /> {tab === 'Usuarios' ? 'Nuevo usuario' : tab === 'Roles' ? 'Nuevo rol' : 'Nuevo permiso'}
        </button>
      </div>

      {#if creating || selected}
        <form class="admin-editor" use:focusEditor onsubmit={save}>
          <div class="admin-toolbar">
            <h2 tabindex="-1">{creating ? (tab === 'Usuarios' ? 'Nuevo usuario' : tab === 'Roles' ? 'Nuevo rol' : 'Nuevo permiso') : selectedUser?.email ?? selectedRole?.name}</h2>
            <button type="button" disabled={busy} onclick={closeEditor}>Cerrar</button>
          </div>
          {#if creating}
            {#if tab === 'Usuarios'}
              <label>Correo <input type="email" bind:value={name} required maxlength="254" /></label>
              <label>Contraseña inicial <input type="password" bind:value={password} required minlength="8" maxlength="128" autocomplete="new-password" /></label>
            {:else}
              <label>Código <input bind:value={name} placeholder={tab === 'Roles' ? 'USER_SUPERVISOR' : 'VER_REPORTES'} pattern={codePattern} maxlength="59" required /></label>
            {/if}
          {/if}
          {#if tab === 'Usuarios' || selectedRole}
            <fieldset>
              <legend>{tab === 'Usuarios' ? 'Roles' : 'Permisos'} · {assigned.length} asignados</legend>
              <input type="search" aria-label="Filtrar asignaciones" placeholder="Filtrar opciones" bind:value={assignmentSearch} />
              <div class="admin-options">
                {#if tab === 'Usuarios'}
                  {#each roleOptions as role (role.name)}
                    <label><input type="checkbox" checked={assigned.includes(role.name)} onchange={(event) => toggleAssignment(role.name, event.currentTarget.checked)} disabled={role.name === admin && selectedUser?.roles.includes(admin)} /> {role.name}</label>
                  {:else}<p>Sin coincidencias.</p>{/each}
                {:else}
                  {#each (selectedRole?.name === admin ? assigned.filter((code) => includes(code, assignmentSearch)) : permissionOptions) as code (code)}
                    <label><input type="checkbox" checked={assigned.includes(code)} onchange={(event) => toggleAssignment(code, event.currentTarget.checked)} disabled={selectedRole?.name === admin} /> {code}</label>
                  {:else}<p>Sin coincidencias.</p>{/each}
                {/if}
              </div>
            </fieldset>
          {/if}
          {#if selectedUser}<label class="admin-check"><input type="checkbox" bind:checked={enabled} disabled={selectedUser.roles.includes(admin)} /> Cuenta activa</label>{/if}
          {#if selectedRole?.name !== admin}<button class="admin-primary" disabled={busy || (tab === 'Usuarios' && !assigned.length)}>Guardar</button>{/if}
        </form>
      {/if}

      {#if tab === 'Usuarios'}
        <div class="admin-list">
          {#each users.items as user (user.id)}
            <div class="admin-row">
              <span class="admin-avatar"><Icon nombre="usuario" size={20} /></span>
              <div class="admin-row-name"><strong>{user.email}</strong><small>{user.roles.map((role) => role.replace(/^USER_/, '').toLowerCase().replaceAll('_', ' ')).join(' · ')}</small></div>
              <span class="admin-pill" class:on={user.enabled}>{user.enabled ? 'Activo' : 'Inactivo'}</span>
              <button disabled={busy} aria-label={'Gestionar cuenta de ' + user.email} onclick={() => editUser(user)}>Gestionar</button>
            </div>
          {:else}<p class="admin-empty">{applied ? 'No hay cuentas para ese correo.' : 'Todavía no hay cuentas.'}</p>{/each}
        </div>
        <div class="admin-pager">
          <span>Página {users.page + 1} · {users.items.length} cuentas</span>
          <div><button disabled={busy || !users.page} onclick={() => { closeEditor(); void perform(() => loadUsers(users.page - 1)); }}>Anterior</button>
          <button disabled={busy || !users.hasNext} onclick={() => { closeEditor(); void perform(() => loadUsers(users.page + 1)); }}>Siguiente</button></div>
        </div>
      {:else}
        <div class="admin-list admin-catalog">
          {#if tab === 'Roles'}
            {#each visibleRoles as role (role.name)}
              <div class="admin-row">
                <span class="admin-avatar"><Icon nombre="config" size={19} /></span>
                <div class="admin-row-name"><strong>{role.name}</strong><small>{role.permissions.length} permisos · {role.builtIn ? 'Del sistema' : 'Personalizado'}</small></div>
                <button disabled={busy} aria-label={'Ver permisos de ' + role.name} onclick={() => editRole(role)}>{role.name === admin ? 'Ver permisos' : 'Asignar permisos'}</button>
              </div>
            {:else}<p class="admin-empty">No hay roles con ese filtro.</p>{/each}
          {:else}
            {#each catalog as code (code)}
              <div class="admin-row">
                <span class="admin-avatar"><Icon nombre="check" size={18} /></span>
                <strong class="admin-row-name">{code}</strong>
                {#if code.startsWith('sidebar.')}<span class="admin-pill on">Navegación</span>{/if}
              </div>
            {:else}<p class="admin-empty">No hay permisos con ese filtro.</p>{/each}
          {/if}
        </div>
      {/if}
    </div>
  {/if}
</section>
