<script lang="ts">
  let { value = $bindable(''), label, busy = false, maxLength = 254, onsearch }: {
    value?: string; label: string; busy?: boolean; maxLength?: number; onsearch: (query: string) => void;
  } = $props();
</script>

<form class="workspace-search" role="search" onsubmit={(event) => { event.preventDefault(); onsearch(value.trim()); }}>
  <input type="search" aria-label={label} placeholder={label} bind:value maxlength={maxLength} />
  <button type="submit" class="workspace-search-button" disabled={busy}>
    Buscar
    <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" aria-hidden="true"><circle cx="10.5" cy="10.5" r="5.5"/><path d="m15 15 4 4"/></svg>
  </button>
</form>
