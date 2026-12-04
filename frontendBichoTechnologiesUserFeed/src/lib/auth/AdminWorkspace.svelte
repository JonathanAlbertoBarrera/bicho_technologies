<script lang="ts">
  import type { Profile } from './client';
  import { canOpenAccess, canOpenCompanies } from './adminNavigation';
  import IdentityPanel from './IdentityPanel.svelte';
  import CompanyPanel from '../empresas/CompanyPanel.svelte';
  import Icon from '../common/components/Icono.svelte';
  import './admin.css';

  let { profile, pending, logout }: { profile: Profile; pending: boolean; logout: () => void } = $props();
  const companies = $derived(canOpenCompanies(profile.permissions));
  const access = $derived(canOpenAccess(profile.permissions));
  let selection = $state<'companies' | 'access'>('companies');
  const active = $derived(companies && (selection === 'companies' || !access) ? 'companies' : 'access');
</script>

<div class="admin-shell">
  <aside class="admin-sidebar">
    <div class="admin-brand"><Icon nombre="inicio" size={27} /><div><strong>Bicho Technologies</strong><small>Administración</small></div></div>
    <nav aria-label="Módulos administrativos">
      {#if companies}
        <button aria-current={active === 'companies' ? 'page' : undefined} onclick={() => selection = 'companies'}><Icon nombre="retail" size={20} /> Empresas</button>
      {/if}
      {#if access}
        <button aria-current={active === 'access' ? 'page' : undefined} onclick={() => selection = 'access'}><Icon nombre="config" size={20} /> Gestión de permisos</button>
      {/if}
    </nav>
    <div class="admin-account"><span title={profile.email}>{profile.email}</span><button disabled={pending} onclick={logout}>Cerrar sesión</button></div>
  </aside>
  <div class="admin-content">
    {#if active === 'companies'}
      <CompanyPanel grants={profile.permissions} />
    {:else if access}
      <IdentityPanel />
    {/if}
  </div>
</div>
