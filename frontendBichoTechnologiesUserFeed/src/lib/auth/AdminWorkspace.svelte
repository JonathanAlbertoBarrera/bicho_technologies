<script lang="ts">
  import { onMount, tick } from 'svelte';
  import type { Profile } from './client';
  import { canOpenAccess, canOpenCatalog, canOpenCompanies, canOpenSystemCatalogs } from './adminNavigation';
  import SystemCatalogPanel from '../catalogossistema/SystemCatalogPanel.svelte';
  import CatalogoPanel from '../catalogo/CatalogoPanel.svelte';
  import IdentityPanel from './IdentityPanel.svelte';
  import CompanyPanel from '../empresas/CompanyPanel.svelte';
  import ThemePicker from './ThemePicker.svelte';
  import type { Theme } from './theme';
  import WorkspaceIcon from './WorkspaceIcon.svelte';
  import mascot from '../../assets/bichoTecMascota.webp';
  import './admin.css';

  let { profile, pending, logout, notice, theme, setTheme }: {
    profile: Profile; pending: boolean; logout: () => void; notice: string; theme: Theme; setTheme: (value: Theme) => void;
  } = $props();
  let drawer: HTMLDialogElement;
  let heading: HTMLDivElement;
  const companies = $derived(canOpenCompanies(profile.permissions));
  const access = $derived(canOpenAccess(profile.permissions));
  let collapsed = $state(false);
  const catalog = $derived(canOpenCatalog(profile.permissions));
  const systemCatalogs = $derived(canOpenSystemCatalogs(profile.permissions));
  let selection = $state<'companies' | 'access' | 'catalog' | 'systemCatalogs'>('companies');
  const active = $derived(
    (selection === 'companies' && companies) || (selection === 'access' && access) || (selection === 'catalog' && catalog) || (selection === 'systemCatalogs' && systemCatalogs)
      ? selection : companies ? 'companies' : catalog ? 'catalog' : systemCatalogs ? 'systemCatalogs' : 'access'
  );

  onMount(() => {
    const desktop = matchMedia('(min-width: 1100px)');
    const resize = () => { if (desktop.matches && drawer.open) drawer.close(); };
    desktop.addEventListener('change', resize);
    return () => desktop.removeEventListener('change', resize);
  });

  async function navigate(module: typeof selection) {
    selection = module;
    drawer.close();
    await tick();
    heading.focus();
  }
</script>

{#snippet brand()}
  <div class="admin-brand">
    <img src={mascot} width="44" height="44" alt="" />
    <div><strong>Bicho Technologies</strong><small>Administración</small></div>
  </div>
{/snippet}

{#snippet navigation()}
  <nav aria-label="Módulos administrativos">
    <strong class="admin-nav-label">Módulos</strong>
    {#if companies}
      <button aria-current={active === 'companies' ? 'page' : undefined} onclick={() => navigate('companies')} aria-label="Empresas y sucursales" title="Empresas y sucursales"><WorkspaceIcon name="companies" /> <span>Empresas y sucursales</span></button>
    {/if}
    {#if catalog}
      <button aria-current={active === 'catalog' ? 'page' : undefined} onclick={() => navigate('catalog')} aria-label="Productos y servicios" title="Productos y servicios"><WorkspaceIcon name="catalog" /> <span>Productos y servicios</span></button>
    {/if}
    {#if systemCatalogs}
      <button aria-current={active === 'systemCatalogs' ? 'page' : undefined} onclick={() => navigate('systemCatalogs')} aria-label="Catálogos del sistema" title="Catálogos del sistema"><WorkspaceIcon name="system-catalogs" /> <span>Catálogos del sistema</span></button>
    {/if}
    {#if access}
      <button aria-current={active === 'access' ? 'page' : undefined} onclick={() => navigate('access')} aria-label="Gestión de permisos" title="Gestión de permisos"><WorkspaceIcon name="access" /> <span>Gestión de permisos</span></button>
    {/if}
  </nav>
  <div class="admin-account">
    <span class="admin-account-avatar" aria-hidden="true">{profile.email.slice(0, 2).toUpperCase()}</span>
    <span class="admin-account-email" title={profile.email}>{profile.email}</span>
    <button disabled={pending} onclick={logout} aria-label="Cerrar sesión" title="Cerrar sesión"><WorkspaceIcon name="exit" size={18} /> <span>Cerrar sesión</span></button>
  </div>
{/snippet}

<div class="admin-shell" class:sidebar-collapsed={collapsed}>
  <aside class="admin-sidebar" id="desktop-sidebar">
    <div class="admin-sidebar-heading">{@render brand()}
      <button class="admin-sidebar-toggle admin-icon-button" title={collapsed ? 'Expandir barra lateral' : 'Colapsar barra lateral'} aria-label={collapsed ? 'Expandir barra lateral' : 'Colapsar barra lateral'} aria-expanded={!collapsed} aria-controls="desktop-sidebar" onclick={() => collapsed = !collapsed}><WorkspaceIcon name="sidebar" /></button>
    </div>
    {@render navigation()}
  </aside>
  <dialog class="admin-drawer" id="admin-drawer" aria-label="Menú administrativo" bind:this={drawer} onclick={(event) => { if (event.target === drawer) drawer.close(); }}>
    <div class="admin-drawer-body">
      <div class="admin-drawer-top">
        {@render brand()}
        <button class="admin-icon-button" aria-label="Cerrar menú" onclick={() => drawer.close()}><WorkspaceIcon name="close" /></button>
      </div>
      {@render navigation()}
    </div>
  </dialog>
  <div class="admin-stage">
    <header class="admin-topbar">
      <button class="admin-menu admin-icon-button" aria-label="Abrir menú" aria-haspopup="dialog" aria-controls="admin-drawer" onclick={() => drawer.showModal()}><WorkspaceIcon name="menu" /></button>
      <span class="admin-location">{active === 'companies' ? 'Empresas y sucursales' : active === 'catalog' ? 'Productos y servicios' : active === 'systemCatalogs' ? 'Catálogos del sistema' : 'Gestión de permisos'}</span>
      <ThemePicker {theme} onchange={setTheme} />
    </header>
    <div class="admin-content" tabindex="-1" bind:this={heading}>
      {#if notice}<p class="admin-feedback failed" role="alert">{notice}</p>{/if}
      {#if active === 'companies'}
        <CompanyPanel grants={profile.permissions} />
      {:else if active === 'catalog'}
        <CatalogoPanel />
      {:else if active === 'systemCatalogs'}
        <SystemCatalogPanel grants={profile.permissions} />
      {:else if access}
        <IdentityPanel />
      {/if}
    </div>
  </div>
</div>
