<script lang="ts">
  import mascot from '../../assets/bichoTecMascota.webp';
  import WorkspaceIcon from './WorkspaceIcon.svelte';

  let { receipt, onclose }: { receipt?: { title: string; name: string }; onclose: () => void } = $props();

  $effect(() => {
    if (!receipt) return;
    const timeout = setTimeout(onclose, 5000);
    return () => clearTimeout(timeout);
  });
</script>

<div class="company-receipt-anchor">
  <div role="status" aria-atomic="true">
    {#if receipt}
      <div class="company-receipt">
        <div class="company-receipt-art" aria-hidden="true">
          <img src={mascot} width="42" height="42" alt="" />
          <svg class="company-receipt-check" viewBox="0 0 24 24" width="21" height="21" fill="none"><path d="m6 12 4 4 8-8" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/></svg>
        </div>
        <div class="company-receipt-message"><strong>{receipt.title}</strong><span>{receipt.name}</span></div>
        <button type="button" aria-label="Cerrar aviso" onclick={onclose}><WorkspaceIcon name="close" size={17} /></button>
      </div>
    {/if}
  </div>
</div>

<style>
.company-receipt-anchor { position: fixed; z-index: 10; inset: 76px max(16px, env(safe-area-inset-right)) auto auto; width: min(360px, calc(100vw - 32px)); pointer-events: none; }
.company-receipt { display: grid; grid-template-columns: 42px minmax(0, 1fr) auto; align-items: center; gap: 12px; padding: 12px; background: var(--admin-surface); border: 1px solid var(--admin-line); border-left: 4px solid var(--admin-accent); border-radius: 13px; box-shadow: 0 10px 28px #0a1e1b38; pointer-events: auto; }
.company-receipt-art { position: relative; }
.company-receipt-art img { display: block; border-radius: 12px; object-fit: contain; }
.company-receipt-check { position: absolute; inset: auto -3px -3px auto; color: var(--admin-on-button); background: var(--admin-button); border-radius: 50%; }
.company-receipt-message { display: grid; line-height: 1.2; gap: 3px; overflow-wrap: anywhere; }
.company-receipt-message span { color: var(--admin-muted); }
.company-receipt button { width: 42px; padding: 0; border-color: transparent; background: transparent; }
</style>
