<script lang="ts">
  import type { ColaId } from './retail-demo';
  let { id, size = 72 }: { id: ColaId; size?: number } = $props();
  const brands = {
    1: { name: 'FARO', shade: '#762436', base: '#c54653', ink: '#ffe5a8' },
    2: { name: 'OLA', shade: '#114578', base: '#227fcb', ink: '#c2f9fa' },
    3: { name: 'BRAVA', shade: '#473579', base: '#7657bd', ink: '#fce496' },
  };
  const brand = $derived(brands[id]);
</script>

<svg viewBox="0 0 72 94" width={size * 72 / 94} height={size} aria-hidden="true">
  <ellipse cx="36" cy="88" rx="23" ry="4" fill="#091726" opacity=".65"/>
  <path d="M18 14 Q18 9 25 8 H47 Q54 9 54 14 L58 22 V77 Q57 84 49 86 H23 Q15 84 14 77 V22Z" fill={brand.shade} stroke="#091726" stroke-width="2"/>
  <path d="M20 17 H50 L54 24 V74 Q53 81 45 82 H23 Q18 81 17 74 V25Z" fill={brand.base}/>
  <path d="M17 60 Q27 57 34 50 T55 35 V45 Q46 49 38 56 T17 69Z" fill={brand.ink} opacity=".19"/>
  <path d="M16 77 Q36 82 56 77 L54 82 Q36 89 18 82Z" fill="#9bb4c3"/>
  <ellipse cx="36" cy="12" rx="18" ry="5" fill="#b9cdd7" stroke="#6f8c9b" stroke-width="1.5"/>
  <ellipse cx="36" cy="12" rx="13" ry="2.5" fill="#718e9f"/>
  <ellipse cx="36" cy="11.5" rx="4.5" ry="1.7" fill="#dce6ec"/>
  <path d="M21 23v46" stroke="#ffffff42" stroke-width="2.5" stroke-linecap="round"/>
  {#if id === 1}
    <path d="M30 39l2-13h8l2 13zm2-15h8l-4-4zM25 27l4-1m14 0l4 1" fill={brand.ink} stroke={brand.ink} stroke-width="1"/>
  {:else if id === 2}
    <path d="M26 33c9 5 12-10 21-4-4 1-5 4-3 7-8 4-13 2-18-3z" fill={brand.ink}/>
  {:else}
    <path d="M36 21c-1 6-9 9-8 15a8 8 0 0 0 16-1c0-5-5-8-5-11-1 3-2 4-3 5 1-3 1-5 0-8z" fill={brand.ink}/>
  {/if}
  <text x="36" y="53" fill={brand.ink} text-anchor="middle" font-family="system-ui, sans-serif" font-size="9" font-weight="800">{brand.name}</text>
  <rect x="26" y="61" width="20" height="12" rx="6" fill={brand.ink}/>
  <text x="36" y="70" fill={brand.shade} text-anchor="middle" font-family="system-ui, sans-serif" font-size="8" font-weight="800">#{id}</text>
</svg>
