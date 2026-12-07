<script lang="ts">
  import { onMount } from 'svelte';
  import type { Theme } from './theme';
  let { theme, onchange }: { theme: Theme; onchange: (value: Theme) => void } = $props();
  let prefersDark = $state(matchMedia('(prefers-color-scheme: dark)').matches);
  const dark = $derived(theme === 'dark' || (theme === 'system' && prefersDark));
  const label = $derived(dark ? 'Cambiar a tema claro' : 'Cambiar a tema oscuro');

  onMount(() => {
    const preference = matchMedia('(prefers-color-scheme: dark)');
    const sync = () => { prefersDark = preference.matches; };
    preference.addEventListener('change', sync);
    return () => preference.removeEventListener('change', sync);
  });
</script>

<button class="theme-toggle" type="button" aria-label={label} title={label} onclick={() => onchange(dark ? 'light' : 'dark')}>
  <svg viewBox="0 0 24 24" width="21" height="21" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
    {#if dark}
      <circle cx="12" cy="12" r="4"/><path d="M12 2.5v2m0 15v2M2.5 12h2m15 0h2M5.4 5.4l1.4 1.4m10.4 10.4 1.4 1.4m0-13.2-1.4 1.4M6.8 17.2l-1.4 1.4"/>
    {:else}
      <path d="M20.5 15A8.8 8.8 0 0 1 9 3.5 8.8 8.8 0 1 0 20.5 15Z"/><path d="M17 3.5v5m-2.5-2.5h5"/>
    {/if}
  </svg>
</button>

<style>
  .theme-toggle { display: inline-grid; place-items: center; flex: none; margin-inline-start: auto; inline-size: 44px; block-size: 44px; padding: 0; border: 1px solid var(--admin-line); border-radius: 50%; background: var(--admin-surface); color: var(--admin-accent); cursor: pointer; }
  .theme-toggle:hover { background: var(--admin-selected); }
</style>
