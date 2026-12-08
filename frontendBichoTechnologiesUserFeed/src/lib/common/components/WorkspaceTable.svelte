<script lang="ts">
  import type { Snippet } from 'svelte';

  let { label, children, layout = 'default' }: {
    label: string; children: Snippet; layout?: 'default' | 'branches';
  } = $props();
</script>

<!-- svelte-ignore a11y_no_noninteractive_tabindex (Permite desplazar la tabla con el teclado) -->
<div class="workspace-table-scroll" class:branches={layout === 'branches'} role="region" aria-label={label} tabindex="0">
  <table aria-label={label}>{@render children()}</table>
</div>

<style>
  .workspace-table-scroll {
    min-width: 0;
    overflow-x: auto;
    background: var(--admin-surface);
    border: 1px solid var(--admin-line);
    border-radius: 12px;
  }
  table {
    width: 100%;
    min-width: 27rem;
    border-collapse: collapse;
    text-align: left;
  }
  .branches table { min-width: 43rem; }
  table :global(th), table :global(td) {
    padding: .65rem .8rem;
    border-bottom: 1px solid var(--admin-line);
    vertical-align: middle;
  }
  table :global(thead th) {
    background: var(--admin-deep);
    color: var(--admin-muted);
    font-size: .875rem;
    font-weight: 700;
  }
  table :global(tbody tr:last-child > *) { border-bottom: none; }
  table :global(tbody tr:focus-within) { background: var(--admin-selected); }
  table :global(td > input:not([type='checkbox'])) { width: 100%; min-width: 5.75rem; }
</style>
