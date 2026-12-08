<script lang="ts">
  import { onMount } from 'svelte';
  import { AuthError, sessionRequest } from '../auth/client';
  import type { Empresa } from './catalogo';
  let { value = $bindable(''), fixed, exclude = [] }: { value?: string; fixed?: Empresa | null; exclude?: string[] } = $props();
  let draft = $state('');
  let query = $state('');
  let page = $state(0);
  let list = $state<Empresa[]>([]);
  let chosen = $state<Empresa>();
  let busy = $state(false);
  let error = $state('');

  async function load(target: number, term: string) {
    if (busy) return;
    busy = true;
    error = '';
    try {
      list = await sessionRequest<Empresa[]>('/api/catalogo/empresas?' + new URLSearchParams({ page: String(target), nombre: term }));
      page = target;
      query = term;
    } catch (e) { error = e instanceof AuthError ? e.message : 'No se pudieron cargar las empresas.'; }
    finally { busy = false; }
  }

  onMount(() => { if (!fixed) void load(0, ''); });
</script>

{#if fixed}
  <label>Empresa <input value={fixed.nombre} readonly /></label>
{:else}
  <div class="catalog-company-picker">
    <label>Buscar empresa
      <span class="catalog-inline"><input type="search" bind:value={draft} maxlength="160" onkeydown={(event) => { if (event.key === 'Enter') { event.preventDefault(); void load(0, draft); } }} />
      <button type="button" disabled={busy} onclick={() => load(0, draft)}>Buscar</button></span>
    </label>
    <label>Empresa
      <select bind:value onchange={(event) => { chosen = list.find((item) => item.id === event.currentTarget.value); }} required>
        <option value="">Seleccionar empresa</option>
        {#if chosen && value === chosen.id && !list.slice(0, 10).some((item) => item.id === chosen?.id)}
          <option value={chosen.id}>{chosen.nombre}</option>
        {/if}
        {#each list.slice(0, 10).filter((item) => !exclude.includes(item.id)) as item (item.id)}
          <option value={item.id} disabled={!item.activa}>{item.nombre}{item.activa ? '' : ' (inactiva)'}</option>
        {/each}
      </select>
    </label>
    {#if page > 0 || list.length > 10}<div class="catalog-inline"><button type="button" disabled={busy || page === 0} onclick={() => load(page - 1, query)}>Anterior</button><button type="button" disabled={busy || list.length <= 10} onclick={() => load(page + 1, query)}>Siguiente</button></div>{/if}
    {#if error}<p role="alert">{error}</p>{/if}
  </div>
{/if}
