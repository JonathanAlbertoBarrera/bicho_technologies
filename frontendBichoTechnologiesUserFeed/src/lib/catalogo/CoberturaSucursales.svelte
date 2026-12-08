<script lang="ts">
  import { onMount } from 'svelte';
  import { sessionRequest, AuthError } from '../auth/client';
  import type { BranchDraft, Cobertura, Sucursal } from './catalogo';
  import WorkspaceTable from '../common/components/WorkspaceTable.svelte';
  import TagsField from './TagsField.svelte';

  let { empresaId, companyPrice, companyTags, saved = [], values = $bindable(), defaultSelected = false, context, onbusy, onhistory }: {
    empresaId: string; companyPrice?: number; companyTags: string; saved?: Cobertura[]; values: BranchDraft[];
    defaultSelected?: boolean; context?: string; onbusy?: (busy: boolean) => void; onhistory?: (row: BranchDraft) => void;
  } = $props();
  let busy = $state(true);
  let error = $state('');
  let clearedPrice = $state<string>();
  const available = $derived(values.filter((row) => row.available));
  const allSelected = $derived(available.length > 0 && available.every((row) => row.activa));

  function toggleAll(checked: boolean) {
    for (const row of available) row.activa = checked;
  }

  async function load() {
    busy = true; error = ''; onbusy?.(true);
    try {
      const branches = await sessionRequest<Sucursal[]>('/api/catalogo/empresas/' + empresaId + '/sucursales' + (context ? '?' + new URLSearchParams({ contexto: context }) : ''));
      const baseline = values;
      values = branches.map((branch) => {
        const previous = baseline.find((row) => row.sucursalId === branch.id);
        const current = saved.find((row) => row.sucursalId === branch.id);
        return { sucursalId: branch.id, nombre: branch.nombre, available: branch.activa, activa: branch.activa && (previous?.activa ?? current?.activa ?? defaultSelected),
          precio: previous ? previous.precio : current?.precioPropio ? current.precio : undefined,
          tags: previous ? previous.tags : current?.etiquetasPropias ? current.etiquetas.join(', ') : undefined,
          recorded: !!current };
      });
    } catch (e) { error = e instanceof AuthError ? e.message : 'No se pudieron cargar las sucursales.'; }
    finally { busy = false; onbusy?.(!!error); }
  }
  onMount(() => { void load(); });
</script>

<div class="coverage-list">
  {#if busy}<p role="status">Cargando sucursales…</p>
  {:else if error}<p role="alert">{error} <button type="button" onclick={load}>Reintentar</button></p>
  {:else if values.length}
    <p class="coverage-hint">Selecciona las sucursales y ajusta el precio o las etiquetas de cada una si hace falta.</p>
    <label class="coverage-toggle coverage-all">
      <input type="checkbox" checked={allSelected} disabled={!available.length} onchange={(event) => toggleAll(event.currentTarget.checked)} />
      Asignar a todas las sucursales activas
    </label>
    <WorkspaceTable label="Asignación por sucursal">
        <thead><tr><th scope="col">Sucursal</th><th scope="col">Precio (MXN)</th><th scope="col">Etiquetas</th>{#if onhistory}<th scope="col">Historial</th>{/if}</tr></thead>
        <tbody>
          {#each values as row (row.sucursalId)}
            <tr class:included={row.activa}>
              <th scope="row"><label class="coverage-toggle"><input type="checkbox" bind:checked={row.activa} disabled={!row.available} />
                <span>{row.nombre}{#if !row.available}<small>Inactiva</small>{/if}</span></label></th>
              <td>{#if row.activa}
                <input aria-label={'Precio de ' + row.nombre} type="number" min="0" max="999999999999.99" step=".01"
                  bind:value={() => clearedPrice === row.sucursalId ? undefined : row.precio ?? companyPrice, (value) => {
                    clearedPrice = value === undefined ? row.sucursalId : undefined;
                    row.precio = value;
                  }}
                  onblur={(event) => {
                    if (!event.currentTarget.validity.badInput) clearedPrice = undefined;
                  }} />
                {#if row.precio !== undefined}
                  <button type="button" class="coverage-reset" onclick={() => row.precio = undefined}>Usar precio de la empresa</button>
                {/if}
              {:else}<small>—</small>{/if}</td>
              <td>{#if row.activa}
                <TagsField bind:value={() => row.tags ?? companyTags, (value) => row.tags = value} label={'Etiquetas de ' + row.nombre} />
                {#if row.tags !== undefined}
                  <button type="button" class="coverage-reset" onclick={() => row.tags = undefined}>Usar etiquetas de la empresa</button>
                {/if}
              {:else}<small>—</small>{/if}</td>
              {#if onhistory}<td>{#if row.recorded}<button type="button" onclick={() => onhistory?.(row)}>Ver</button>{/if}</td>{/if}
            </tr>
          {/each}
        </tbody>
    </WorkspaceTable>
  {:else}<p>Esta empresa aún no tiene sucursales registradas.</p>{/if}
</div>
