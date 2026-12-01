<script lang="ts">
  import { onMount } from 'svelte';
  import { apiRequest, AuthError, authPost, type Profile } from './client';
  let { profile, pending, logout }: { profile: Profile; pending: boolean; logout: () => void } = $props();
  interface Role { name: string; permissions: string[]; builtIn: boolean }
  let users = $state<Profile[]>([]);
  let roles = $state<Role[]>([]);
  let permissions = $state<string[]>([]);
  let tab = $state<'Usuarios' | 'Roles' | 'Permisos'>('Usuarios');
  let page = $state(0);
  let busy = $state(false);
  let message = $state('');
  let email = $state('');
  let password = $state('');
  let userRole = $state('USER_ENCUESTADO');
  let roleName = $state('');
  let permissionName = $state('');
  let edits = $state<Record<string, { role: string; enabled: boolean }>>({});
  let grants = $state<Record<string, string[]>>({});
  const codePattern = '[A-Z][A-Z0-9_]{2,59}';
  let refreshing: Promise<void> | undefined;

  async function request<T>(path: string, method?: string, data?: object) {
    try {
      return await apiRequest<T>('/api/admin' + path, method, data);
    } catch (error) {
      if (!(error instanceof AuthError) || error.status !== 401) throw error;
      refreshing ??= authPost('refresh').finally(() => { refreshing = undefined; });
      await refreshing;
      return apiRequest<T>('/api/admin' + path, method, data);
    }
  }

  async function load() {
    [users, roles, permissions] = await Promise.all([
      request<Profile[]>('/users?page=' + page), request<Role[]>('/roles'), request<string[]>('/permissions'),
    ]);
    edits = Object.fromEntries(users.map((user) => [user.id, { role: user.role, enabled: user.enabled }]));
    grants = Object.fromEntries(roles.map((role) => [role.name, role.permissions]));
  }

  async function perform(operation: () => Promise<unknown>, success = '') {
    if (busy) return;
    busy = true;
    message = '';
    try {
      await operation();
      message = success;
    } catch (error) {
      message = error instanceof AuthError ? error.message : 'No se pudo conectar con la API.';
    } finally {
      busy = false;
    }
  }

  async function mutate(path: string, method: string, data: object | undefined, success: string) {
    await perform(async () => { await request(path, method, data); await load(); }, success);
  }

  async function movePage(delta: number) {
    const previous = page;
    await perform(async () => {
      page += delta;
      try { await load(); } catch (error) { page = previous; throw error; }
    });
  }

  onMount(() => { void perform(load); });
</script>

<section class="identity-panel" aria-labelledby="identidad">
  <header><div><h1 id="identidad">Gestión de acceso</h1><p>{profile.email}</p></div>
    <button disabled={pending || busy} onclick={logout}>Cerrar sesión</button>
  </header>
  <nav aria-label="Gestión de acceso">
    {#each ['Usuarios', 'Roles', 'Permisos'] as item}
      <button aria-pressed={tab === item} onclick={() => (tab = item as typeof tab)}>{item}</button>
    {/each}
  </nav>
  {#if message}<p class="status" role="status">{message}</p>{/if}
  {#if tab === 'Usuarios'}
    <form onsubmit={(event) => { event.preventDefault(); void mutate('/users', 'POST', { email, password, role: userRole }, 'Usuario creado'); password = ''; }}>
      <label>Correo <input type="email" bind:value={email} required maxlength="254" /></label>
      <label>Contraseña inicial <input type="password" bind:value={password} required minlength="8" maxlength="128" autocomplete="new-password" /></label>
      <label>Rol <select bind:value={userRole}>{#each roles as role}<option value={role.name}>{role.name}</option>{/each}</select></label>
      <button class="primary" disabled={busy || !roles.length}>Crear usuario</button>
    </form>
    <ul>
      {#each users as user (user.id)}
        <li>
          <strong>{user.email}</strong>
          <label>Rol <select bind:value={edits[user.id].role} disabled={user.role === 'USER_ADMINISTRADORJ'}>
            {#each roles as role}<option value={role.name}>{role.name}</option>{/each}
          </select></label>
          <label class="check"><input type="checkbox" bind:checked={edits[user.id].enabled} disabled={user.role === 'USER_ADMINISTRADORJ'} /> Activo</label>
          <button disabled={busy || user.role === 'USER_ADMINISTRADORJ'} onclick={() => mutate('/users/' + user.id, 'PUT', edits[user.id], 'Usuario actualizado')}>Guardar</button>
        </li>
      {/each}
    </ul>
    <div class="pager">
      <button disabled={busy || page === 0} onclick={() => movePage(-1)}>Anterior</button>
      <span>Página {page + 1}</span>
      <button disabled={busy || users.length < 50} onclick={() => movePage(1)}>Siguiente</button>
    </div>
  {:else if tab === 'Roles'}
    <form onsubmit={(event) => { event.preventDefault(); void mutate('/roles', 'POST', { name: roleName }, 'Rol creado'); }}>
      <label>Nombre del rol <input bind:value={roleName} placeholder="USER_SUPERVISOR" pattern={codePattern} required /></label>
      <button class="primary" disabled={busy}>Crear rol</button>
    </form>
    <ul>
      {#each roles as role (role.name)}
        <li class="role">
          <strong>{role.name}</strong>
          {#if role.name === 'USER_ADMINISTRADORJ'}
            <span>GESTIONAR_IDENTIDAD</span>
          {:else}
            <fieldset><legend>Permisos</legend>
              {#each permissions.filter((name) => name !== 'GESTIONAR_IDENTIDAD') as name (name)}
                <label class="check"><input type="checkbox" value={name} bind:group={grants[role.name]} /> {name}</label>
              {/each}
            </fieldset>
            <button disabled={busy} onclick={() => mutate('/roles/' + role.name, 'PUT', { permissions: grants[role.name] }, 'Permisos guardados')}>Guardar permisos</button>
            {#if !role.builtIn}<button disabled={busy} onclick={() => mutate('/roles/' + role.name, 'DELETE', undefined, 'Rol eliminado')}>Eliminar rol</button>{/if}
          {/if}
        </li>
      {/each}
    </ul>
  {:else}
    <form onsubmit={(event) => { event.preventDefault(); void mutate('/permissions', 'POST', { name: permissionName }, 'Permiso creado'); }}>
      <label>Nombre del permiso <input bind:value={permissionName} placeholder="VER_REPORTES" pattern={codePattern} required /></label>
      <button class="primary" disabled={busy}>Crear permiso</button>
    </form>
    <ul>
      {#each permissions as permission (permission)}
        <li><strong>{permission}</strong>
          {#if permission !== 'GESTIONAR_IDENTIDAD'}<button disabled={busy} onclick={() => mutate('/permissions/' + permission, 'DELETE', undefined, 'Permiso eliminado')}>Eliminar</button>{/if}
        </li>
      {/each}
    </ul>
  {/if}
</section>

<style>
  section { min-width: 0; width: 100%; border: 1px solid var(--border-subtle); padding: clamp(12px, 3vw, 26px); background: var(--bg-sunken); border-radius: 16px; }
  header, nav, form, li, .pager { display: flex; align-items: end; flex-wrap: wrap; gap: 8px; }
  header, .pager { justify-content: space-between; align-items: center; }
  h1, p { margin: 0; }
  h1 { color: var(--accent-mint); font-size: 1.85rem; }
  nav { margin-block: 12px; }
  form { border: 1px solid var(--border-subtle); border-radius: 9px; padding: 10px; }
  label { display: grid; gap: 3px; }
  .check { display: flex; align-items: center; gap: 5px; align-self: center; }
  input, select, button { font-size: .95rem; border: 1px solid var(--border-subtle); min-height: 36px; border-radius: 6px; padding: 5px 8px; color: var(--text-main); background: var(--bg-main); }
  input[type=checkbox] { min-height: 0; accent-color: var(--accent-mint); }
  button { cursor: pointer; }
  button:disabled { opacity: .55; cursor: default; }
  .primary, nav button[aria-pressed=true] { background: var(--accent-mint); color: var(--bg-sunken); }
  ul { display: grid; gap: 6px; list-style: none; padding: 0; margin-block: 12px; }
  li { align-items: center; border-bottom: 1px solid var(--border-subtle); padding: 6px 0; }
  li strong { margin-right: auto; overflow-wrap: anywhere; }
  fieldset { border: 1px solid var(--border-subtle); }
  .status { color: var(--highlight-yellow); margin-bottom: 8px; }
</style>
