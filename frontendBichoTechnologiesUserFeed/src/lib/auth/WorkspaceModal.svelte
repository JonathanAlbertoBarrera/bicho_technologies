<script lang="ts">
  import type { Snippet } from 'svelte';
  import WorkspaceIcon from './WorkspaceIcon.svelte';

  let { open, title, busy = false, wide = false, table = false, onclose, children }: {
    open: boolean; title: string; busy?: boolean; wide?: boolean; table?: boolean; onclose: () => void; children: Snippet;
  } = $props();
  let dialog = $state<HTMLDialogElement>();
  const titleId = $props.id();

  $effect(() => {
    if (!dialog) return;
    if (open && !dialog.open) dialog.showModal();
    else if (!open && dialog.open) dialog.close();
  });
</script>

<dialog class="workspace-modal" class:wide class:table bind:this={dialog} aria-labelledby={titleId} oncancel={(event) => event.preventDefault()}>
  {#if open}
    <div class="workspace-modal-inner">
      <header>
        <h2 id={titleId}>{title}</h2>
        <button type="button" class="admin-icon-button" aria-label="Cerrar ventana" disabled={busy} onclick={onclose}><WorkspaceIcon name="close" size={20} /></button>
      </header>
      {@render children()}
    </div>
  {/if}
</dialog>
