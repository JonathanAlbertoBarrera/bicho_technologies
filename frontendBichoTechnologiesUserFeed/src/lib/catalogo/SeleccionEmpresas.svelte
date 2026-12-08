<script lang="ts">
  import { onMount } from 'svelte';
  import { AuthError, sessionRequest } from '../auth/client';
  import PageNavigation from '../common/components/PageNavigation.svelte';
  import type { Empresa, Pagina } from './catalogo';
  let { selected, excluded = [], ontoggle }: {
    selected: string[]; excluded?: string[]; ontoggle: (company: Empresa, checked: boolean) => void;
  } = $props();
  let rows = $state<Empresa[]>([]);
  let page = $state(0);
  let totalPages = $state(0);
  let draft = $state('');
  let query = $state('');
  let busy = $state(false);
  let fail = $state('');

  async function load(target: number, term = query) {
    if (busy) return;
    busy = true;
    fail = '';
    try {
      const result = await sessionRequest<Pagina<Empresa>>('/api/catalogo/empresas/pagina?' + new URLSearchParams({ page: String(target), nombre: term }));
      rows = result.items;
      page = result.page;
      totalPages = result.totalPages;
      query = term;
    } catch (e) { fail = e instanceof AuthError ? e.message : 'No se pudieron cargar las empresas.'; }
    finally { busy = false; }
  }

  onMount(() => { void load(0); });
</script>

<div class="company-selection">
  <div class="catalog-inline">
    <input type="search" aria-label="Buscar empresa" placeholder="Buscar empresa" bind:value={draft} maxlength="160"
      onkeydown={(event) => { if (event.key === 'Enter') { event.preventDefault(); void load(0, draft.trim()); } }} />
    <button type="button" disabled={busy} onclick={() => load(0, draft.trim())}>Buscar</button>
    <small>{selected.length} {selected.length === 1 ? 'seleccionada' : 'seleccionadas'}</small>
  </div>
  {#if fail}<p class="admin-feedback failed" role="alert">{fail}</p>{/if}
  <ul aria-busy={busy}>
    {#each rows as company (company.id)}
      <li><label><input type="checkbox" checked={selected.includes(company.id)} disabled={!company.activa || excluded.includes(company.id)}
        onchange={(event) => ontoggle(company, event.currentTarget.checked)} />
        <span>{company.nombre}{#if !company.activa}<small>Inactiva</small>{:else if excluded.includes(company.id)}<small>Ya asignada</small>{/if}</span></label></li>
    {:else}<li>{busy ? 'Cargando empresas…' : 'No hay empresas con ese filtro.'}</li>{/each}
  </ul>
  <PageNavigation {page} {totalPages} {busy} onpage={(target) => void load(target)} />
</div>
