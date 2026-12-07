<script lang="ts">
  import { untrack } from 'svelte';
  import SeleccionEmpresas from './SeleccionEmpresas.svelte';
  import { AuthError, sessionRequest } from '../auth/client';
  import type { Empresa, Sucursal, VinculoEmpresa } from './catalogo';

  let { value = $bindable(), valid = $bindable(false) }: { value: VinculoEmpresa[]; valid?: boolean } = $props();
  type Grupo = { empresaId: string; empresa: string; sucursales: string[] };
  let groups = $state<Grupo[]>([]);
  let branchMode = $state(false);
  const modeId = $props.id();
  let initialized = false;
  const initial = untrack(() => value);
  let branches = $state<Record<string, Sucursal[]>>({});
  let errors = $state<Record<string, string>>({});
  let loading = $state<Record<string, boolean>>({});

  $effect(() => { valid = groups.length > 0 && (!branchMode || groups.every((group) => group.sucursales.length > 0)); });

  function sync() {
    value = groups.flatMap<VinculoEmpresa>((g) => branchMode
      ? g.sucursales.map((sucursalId) => ({ empresaId: g.empresaId, empresa: g.empresa, sucursalId }))
      : [{ empresaId: g.empresaId, empresa: g.empresa, sucursalId: null }]);
  }

  $effect(() => {
    if (initialized) return;
    initialized = true;
    branchMode = initial.some((row) => row.sucursalId !== null);
    groups = [...new Map(initial.map((row) => [row.empresaId, {
      empresaId: row.empresaId, empresa: row.empresa,
      sucursales: initial.filter((entry) => entry.empresaId === row.empresaId).flatMap((entry) => entry.sucursalId ? [entry.sucursalId] : []),
    }])).values()];
    if (branchMode) for (const group of groups) void load(group.empresaId);
  });

  async function load(id: string) {
    if (loading[id] || branches[id]) return;
    loading[id] = true;
    errors[id] = '';
    try { branches[id] = await sessionRequest<Sucursal[]>('/api/catalogo/empresas/' + id + '/sucursales'); }
    catch (e) { errors[id] = e instanceof AuthError ? e.message : 'No se pudieron cargar las sucursales.'; }
    finally { loading[id] = false; }
  }

  function toggle(company: Empresa, checked: boolean) {
    groups = checked ? [...groups, { empresaId: company.id, empresa: company.nombre, sucursales: [] }]
      : groups.filter((g) => g.empresaId !== company.id);
    if (checked && branchMode) void load(company.id);
    sync();
  }

  function mode(byBranch: boolean) {
    branchMode = byBranch;
    if (byBranch) for (const group of groups) void load(group.empresaId);
    sync();
  }

  function setBranch(group: Grupo, id: string, checked: boolean) {
    group.sucursales = checked ? [...group.sucursales, id] : group.sucursales.filter((entry) => entry !== id);
    sync();
  }
</script>

<div class="membership-picker">
  <fieldset>
    <legend>Nivel de acceso <span class="required-mark" aria-hidden="true">*</span></legend>
    <label><input type="radio" name={modeId} checked={!branchMode} onchange={() => mode(false)} /> Empresas completas</label>
    <label><input type="radio" name={modeId} checked={branchMode} onchange={() => mode(true)} /> Sucursales específicas</label>
  </fieldset>
  <SeleccionEmpresas selected={groups.map((g) => g.empresaId)} ontoggle={toggle} />
  {#each groups as group (group.empresaId)}
    <section class="membership-company">
      <header><strong>{group.empresa}</strong><button type="button" onclick={() => toggle({ id: group.empresaId, nombre: group.empresa, activa: true }, false)}>Quitar</button></header>
      {#if branchMode}
        {#if loading[group.empresaId]}<small>Cargando sucursales…</small>
        {:else if errors[group.empresaId]}<p role="alert">{errors[group.empresaId]}</p><button type="button" onclick={() => load(group.empresaId)}>Reintentar</button>
        {:else}
          {#each branches[group.empresaId] ?? [] as branch (branch.id)}
            <label><input type="checkbox" disabled={!branch.activa && !group.sucursales.includes(branch.id)} checked={group.sucursales.includes(branch.id)}
              onchange={(event) => setBranch(group, branch.id, event.currentTarget.checked)} /> {branch.nombre}{branch.activa ? '' : ' (inactiva)'}</label>
          {:else}<small>Esta empresa todavía no tiene sucursales.</small>{/each}
          {#if !group.sucursales.length}<small>Selecciona las sucursales que podrá gestionar.</small>{/if}
        {/if}
      {:else}<small>Todas las sucursales de esta empresa.</small>{/if}
    </section>
  {/each}
</div>

<style>
  .membership-picker { display: grid; gap: 10px; }
  .membership-picker fieldset { display: grid; gap: 6px; }
  .membership-picker label { display: flex; align-items: center; gap: 6px; }
  .membership-company { display: grid; gap: 6px; padding: 10px; border: 1px solid var(--admin-line); border-radius: 10px; }
  .membership-company header { display: flex; align-items: center; justify-content: space-between; gap: 6px; }
</style>
