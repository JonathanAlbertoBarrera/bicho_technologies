<script lang="ts">
  import WorkspaceModal from '../auth/WorkspaceModal.svelte';
  import { etiquetas } from './catalogo';
  let { value = $bindable(''), label }: { value?: string; label: string } = $props();
  let next = $state('');
  let open = $state(false);
  let error = $state('');
  const current = $derived(etiquetas(value));

  function add() {
    const tag = next.trim().toLocaleLowerCase('es-MX');
    if (!tag) { error = 'Escribe el nombre de la etiqueta.'; return; }
    if (tag.includes(',')) { error = 'Agrega una etiqueta a la vez.'; return; }
    if (current.some((name) => name.toLocaleLowerCase('es-MX') === tag)) { error = 'Esa etiqueta ya está en la lista.'; return; }
    if (current.length >= 20) { error = 'Puedes usar hasta 20 etiquetas.'; return; }
    value = [...current, tag].join(', ');
    open = false;
  }
</script>

<div class="tag-field" role="group" aria-label={label}>
  <div class="tag-pills">
    {#each current as tag (tag)}
      <button type="button" aria-label={'Quitar etiqueta ' + tag} onclick={() => value = current.filter((entry) => entry !== tag).join(', ')}>{tag} <span aria-hidden="true">×</span></button>
    {/each}
    <button class="tag-add" type="button" title={label} aria-label={'Agregar etiqueta. ' + label} disabled={current.length >= 20}
      onclick={() => { next = ''; error = ''; open = true; }}>
      <svg viewBox="0 0 20 20" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" aria-hidden="true"><path d="M10 4v12M4 10h12"/></svg>
    </button>
  </div>
</div>
<WorkspaceModal {open} title="Nueva etiqueta" onclose={() => open = false}>
  <div class="workspace-modal-form">
    <label><span>Nombre <span class="required-mark" aria-hidden="true">*</span></span><input bind:value={next} maxlength="48" required
      placeholder="Ej. refrescos" onkeydown={(event) => { if (event.key === 'Enter') { event.preventDefault(); add(); } }} /></label>
    {#if error}<p class="admin-feedback failed" role="alert">{error}</p>{/if}
    <footer><button type="button" onclick={() => open = false}>Cancelar</button><button type="button" class="admin-primary" onclick={add}>Agregar etiqueta</button></footer>
  </div>
</WorkspaceModal>
