<script lang="ts">
  let { name, size = 22 }: { name: 'studies' | 'system-catalogs' | 'add' | 'catalog' | 'companies' | 'access' | 'sidebar' | 'menu' | 'close' | 'exit' | 'theme'; size?: number } = $props();
</script>

<svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
  {#if name === 'companies'}
    <path d="M3 20h18M5 20V9l8-5v16M13 10l6 3v7M8 11.5l2-1.25M8 15l2-1.25"/>
    <path d="M16 15.5l1 .5M8 20v-2l2-1.25V20" stroke="var(--admin-accent)"/>
  {:else if name === 'studies'}
    <rect x="4" y="4" width="16" height="16" rx="2.5" /><path d="M8 16v-3m4 3V9m4 7v-5" stroke="var(--admin-accent)" />
  {:else if name === 'system-catalogs'}
    <rect x="5" y="3.5" width="14" height="17" rx="2" /><path d="M8.5 3.5v17m3.5-12h4m-4 4h4m-4 4h2" />
    <path d="M3.5 8h3m-3 4h3m-3 4h3" stroke="var(--admin-accent)" />
  {:else if name === 'add'}
    <path d="M12 5v14M5 12h14" />
  {:else if name === 'catalog'}
    <path d="m3.5 8 8.5-4.5L20.5 8v9L12 21.5 3.5 17V8Zm0 0 8.5 4.5L20.5 8M12 12.5v9m-4-16 8.5 4.5v4" />
    <path d="M17 3v4m-2-2h4" stroke="var(--admin-accent)"/>
  {:else if name === 'access'}
    <path d="M12 3c2.5 1.8 4.6 2.5 7 3v5.5c0 4.2-2.9 7.1-7 9.5-4.1-2.4-7-5.3-7-9.5V6c2.4-.5 4.5-1.2 7-3Z"/>
    <circle cx="12" cy="10.5" r="1.8" stroke="var(--admin-accent)"/><path d="M12 12.5v3" stroke="var(--admin-accent)"/>
  {:else if name === 'sidebar'}
    <rect x="3" y="5" width="18" height="14" rx="2.5"/><path d="M9 5v14M5.5 9h1M5.5 12h1" />
  {:else if name === 'menu'}
    <path d="M4 6h16M4 12h11M4 18h16"/><circle cx="19" cy="12" r="1" fill="currentColor" stroke="none"/>
  {:else if name === 'close'}
    <path d="m6 6 12 12M18 6 6 18"/>
  {:else if name === 'exit'}
    <path d="M11 4H6a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h5M9 12h11m-4-4 4 4-4 4"/>
  {:else}
    <path d="M18.5 14.5A7 7 0 0 1 9.5 5a7.4 7.4 0 1 0 9 9.5Z"/><path d="M17 4v4m-2-2h4m1 3v2m-1-1h2" stroke="var(--admin-accent)"/>
  {/if}
</svg>
