<script lang="ts" generics="Row">
  import type { Snippet } from 'svelte';

  let { label, columns, rows, key, selected, cells }: {
    label: string;
    columns: { label: string; size?: 'action' | 'wide-action' | 'state' }[];
    rows: Row[];
    key: (row: Row) => string;
    selected?: string;
    cells: Snippet<[Row]>;
  } = $props();
</script>

<div class="directory-table">
  <table aria-label={label}>
    <thead><tr>
      {#each columns as column}
        <th scope="col" class={column.size}>{column.label}</th>
      {/each}
    </tr></thead>
    <tbody>
      {#each rows as row (key(row))}
        <tr class:selected={selected === key(row)}>{@render cells(row)}</tr>
      {/each}
    </tbody>
  </table>
</div>

<style>
  .directory-table { min-width: 0; }
  table { width: 100%; table-layout: fixed; border-collapse: separate; border-spacing: 0 5px; text-align: left; }
  th, tbody :global(tr > *) { padding: 9px clamp(6px, 1.2vw, 16px); }
  thead th { color: var(--admin-muted); font-size: .94rem; font-weight: 400; }
  th.action { width: 128px; }
  th.wide-action { width: 235px; }
  @media (width < 800px) { th.wide-action { width: 110px; } }
  th.state { width: 126px; }
  tbody :global(tr > *) { overflow-wrap: anywhere; background: var(--admin-surface); border-block: 1px solid var(--admin-line); }
  tbody :global(tr > :first-child) { border-left: 1px solid var(--admin-line); border-radius: 10px 0 0 10px; }
  tbody :global(tr > :last-child) { border-right: 1px solid var(--admin-line); border-radius: 0 10px 10px 0; }
  tbody tr.selected :global(td), tbody tr.selected :global(th), tbody tr:hover :global(td), tbody tr:hover :global(th) { background: var(--admin-selected); }
  @media (width < 620px) {
    th.action { width: 82px; }
    th.state { width: 71px; }
  }
</style>
