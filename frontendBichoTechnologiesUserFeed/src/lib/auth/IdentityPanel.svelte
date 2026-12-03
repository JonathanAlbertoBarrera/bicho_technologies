<script lang="ts">
  import { onMount } from 'svelte';
  import { sessionRequest, AuthError, type Profile } from './client';
  import CompanyPanel from '../empresas/CompanyPanel.svelte';
  let { profile, pending, logout }: { profile: Profile; pending: boolean; logout: () => void } = $props();
  interface Role { name: string; permissions: string[]; builtIn: boolean }
  let users = $state<Profile[]>([]);
  let roles = $state<Role[]>([]);
  let permissions = $state<string[]>([]);
  const hasIdentity = $derived(profile.permissions.includes('GESTIONAR_IDENTIDAD'));
  const hasCompanies = $derived(profile.permissions.some((code) => code.startsWith('EMPRESA_')));
  let tab = $state('Usuarios');
  const activeTab = $derived(hasIdentity ? tab : 'Empresas');
  let page = $state(0);
  let busy = $state(false);
  let message = $state('');
  let email = $state('');
  let password = $state('');
  let userRoles = $state<string[]>(['USER_ENCUESTADO']);
  let roleName = $state('');
  let permissionName = $state('');
  let edits = $state<Record<string, { roles: string[]; enabled: boolean }>>({});
  let grants = $state<Record<string, string[]>>({});
  const codePattern = '[A-Z][A-Z0-9_]{2,59}';
  function request<T>(path: string, method?: string, data?: object) {
    return sessionRequest<T>('/api/admin' + path, method, data);
  }

  async function load() {
    [users, roles, permissions] = await Promise.all([
      request<Profile[]>('/users?page=' + page), request<Role[]>('/roles'), request<string[]>('/permissions'),
    ]);
    edits = Object.fromEntries(users.map((user) => [user.id, { roles: [...user.roles], enabled: user.enabled }]));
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

  onMount(() => { if (hasIdentity) void perform(load); });
</script>

<section class="identity-panel" aria-labelledby="identidad">
  <header><div><h1 id="identidad">{hasIdentity ? 'Gestión de acceso' : 'Gestión de empresas'}</h1><p>{profile.email}</p></div>
    <button disabled={pending || busy} onclick={logout}>Cerrar sesión</button>
  </header>
  <nav aria-label="Gestión de acceso">
    {#each [...(hasIdentity ? ['Usuarios', 'Roles', 'Permisos'] : []), ...(hasCompanies ? ['Empresas'] : [])] as item}
      <button aria-pressed={activeTab === item} onclick={() => (tab = item)}>{item}</button>
    {/each}
  </nav>
  {#if message}<p class="status" role="status">{message}</p>{/if}
  {#if activeTab === 'Empresas'}
    <CompanyPanel grants={profile.permissions} />
  {:else if activeTab === 'Usuarios'}
    <form onsubmit={(event) => { event.preventDefault(); void mutate('/users', 'POST', { email, password, roles: userRoles }, 'Usuario creado'); password = ''; }}>
      <label>Correo <input type="email" bind:value={email} required maxlength="254" /></label>
      <label>Contraseña inicial <input type="password" bind:value={password} required minlength="8" maxlength="128" autocomplete="new-password" /></label>
      <fieldset><legend>Roles</legend>
        {#each roles as role (role.name)}
          <label class="check"><input type="checkbox" value={role.name} bind:group={userRoles} /> {role.name}</label>
        {/each}
      </fieldset>
      <button class="primary" disabled={busy || !roles.length || !userRoles.length}>Crear usuario</button>
    </form>
    <ul>
      {#each users as user (user.id)}
        <li>
          <strong>{user.email}</strong>
          <fieldset><legend>Roles</legend>
            {#each roles as role (role.name)}
              <label class="check"><input type="checkbox" value={role.name} bind:group={edits[user.id].roles}
                disabled={role.name === 'USER_ADMINISTRADORJ' && user.roles.includes(role.name)} /> {role.name}</label>
            {/each}
          </fieldset>
          <label class="check"><input type="checkbox" bind:checked={edits[user.id].enabled} disabled={user.roles.includes('USER_ADMINISTRADORJ')} /> Activo</label>
          <button disabled={busy || !edits[user.id].roles.length} onclick={() => mutate('/users/' + user.id, 'PUT', edits[user.id], 'Usuario actualizado')}>Guardar</button>
        </li>
      {/each}
    </ul>
    <div class="pager">
      <button disabled={busy || page === 0} onclick={() => movePage(-1)}>Anterior</button>
      <span>Página {page + 1}</span>
      <button disabled={busy || users.length < 50} onclick={() => movePage(1)}>Siguiente</button>
    </div>
  {:else if activeTab === 'Roles'}
    <form onsubmit={(event) => { event.preventDefault(); void mutate('/roles', 'POST', { name: roleName }, 'Rol creado'); }}>
      <label>Nombre del rol <input bind:value={roleName} placeholder="USER_SUPERVISOR" pattern={codePattern} required /></label>
      <button class="primary" disabled={busy}>Crear rol</button>
    </form>
    <ul>
      {#each roles as role (role.name)}
        <li class="role">
          <strong>{role.name}</strong>
          {#if role.name === 'USER_ADMINISTRADORJ'}
            <span>{role.permissions.join(' · ')}</span>
          {:else}
            <fieldset><legend>Permisos</legend>
              {#each permissions.filter((name) => name !== 'GESTIONAR_IDENTIDAD') as name (name)}
                <label class="check"><input type="checkbox" value={name} bind:group={grants[role.name]} /> {name}</label>
              {/each}
            </fieldset>
            <button disabled={busy} onclick={() => mutate('/roles/' + role.name, 'PUT', { permissions: grants[role.name] }, 'Permisos guardados')}>Guardar permisos</button>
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
  input, button { font-size: .95rem; border: 1px solid var(--border-subtle); min-height: 36px; border-radius: 6px; padding: 5px 8px; color: var(--text-main); background: var(--bg-main); }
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
