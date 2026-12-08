<script lang="ts">
  let { page, totalPages, busy = false, onpage }: {
    page: number; totalPages: number; busy?: boolean; onpage: (page: number) => void;
  } = $props();
  const last = $derived(Math.max(0, totalPages - 1));
  const visible = $derived([...new Set([0, page - 1, page, page + 1, last].filter((n) => n >= 0 && n <= last))].sort((a, b) => a - b));
</script>

<nav class="page-nav" aria-label="Paginación">
  <span class="page-summary" aria-live="polite">Página {page + 1} de {last + 1}</span>
  <div class="page-buttons">
  <button type="button" aria-label="Página anterior" disabled={busy || page <= 0} onclick={() => onpage(page - 1)}>
    <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true"><path d="m14 6-6 6 6 6"/></svg>
  </button>
  {#each visible as number, index (number)}
    {#if index && number - visible[index - 1] > 1}<span aria-hidden="true">…</span>{/if}
    <button type="button" aria-label={'Página ' + (number + 1)} aria-current={number === page ? 'page' : undefined}
      disabled={busy || number === page} onclick={() => onpage(number)}>{number + 1}</button>
  {/each}
  <button type="button" aria-label="Página siguiente" disabled={busy || page >= last} onclick={() => onpage(page + 1)}>
    <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true"><path d="m10 6 6 6-6 6"/></svg>
  </button>
  </div>
</nav>

<style>
  .page-nav { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 5px; padding-block: 10px; color: var(--admin-muted); }
  .page-buttons { display: flex; align-items: center; flex-wrap: wrap; gap: 5px; }
  .page-summary { padding-inline-end: 8px; }
  .page-nav button { min-width: 42px; padding-inline: 6px; background: var(--admin-surface); }
  .page-nav button[aria-current="page"] { opacity: 1; background: var(--admin-selected); color: var(--admin-accent); border-color: var(--admin-accent); }
</style>
