<script lang="ts">
  let { service }: { service: 'Fruta y verdura' | 'Café de máquina' } = $props();
</script>

<svg viewBox="0 0 126 88" width="126" height="88" aria-hidden="true">
  <ellipse cx="62" cy="78" rx="50" ry="6" fill="#091726" opacity=".55"/>
  {#if service === 'Fruta y verdura'}
    <path d="M25 42l17-12h62l-12 17H29z" fill="#ba794f" stroke="#382b32" stroke-width="2"/>
    <path d="M78 39c-4-12 1-20 9-25 1 8 0 15-4 21 4-8 10-11 16-11-2 11-9 16-19 18" fill="#6ae5c9" stroke="#173f48" stroke-width="2"/>
    <path d="M66 40c-1-8-5-15-12-19-1 8 2 14 7 19" fill="#4fba7a"/>
    <path d="M47 45c-7-12 0-23 8-21 9 0 8 11 5 16" fill="#f7a746" stroke="#763b37" stroke-width="2"/>
    <path d="M68 45l15-17c5 0 8 2 7 6L75 49" fill="#ff9970" stroke="#873f38" stroke-width="2"/>
    <path d="M32 47c-2-11 5-17 11-13 4-3 10 0 12 5 2 7-4 11-7 12z" fill="#ff8882" stroke="#783c45" stroke-width="2"/>
    <path d="M43 34l2-7 7-1" fill="none" stroke="#64b678" stroke-width="3" stroke-linecap="round"/>
    <path d="M21 45h79l-9 30H30z" fill="#ab663e" stroke="#553a39" stroke-width="2"/>
    <path d="M24 50h73l-3 8H27zm5 13h64l-2 7H31z" fill="#e5a46b"/>
    <path d="M37 51l4 24m44-24l-4 24" stroke="#6d4638" stroke-width="3"/>
    <path d="M48 57h25v8H48z" fill="#fce496"/><path d="M53 61h15" stroke="#925b45"/>
  {:else}
    <path d="M29 22l16-9h52l-12 9v48l-17 8H29z" fill="#124363" stroke="#091726" stroke-width="2"/>
    <path d="M85 22l12-9v54l-12 10z" fill="#2377c4" stroke="#091726" stroke-width="2"/>
    <path d="M32 23h52v48H32z" fill="#6ae5c9"/>
    <path d="M38 28h39v12H38z" fill="#14344e"/><rect x="43" y="31" width="17" height="5" rx="2" fill="#4ce0e5"/><circle cx="68" cy="34" r="2.5" fill="#fce496"/>
    <path d="M40 43h35v23H40z" fill="#163248"/><path d="M51 43h13v5H51z" fill="#91a7b3"/>
    <path d="M57 49v5" stroke="#f0a16c" stroke-width="2" stroke-linecap="round"/>
    <path d="M63 56h4c4 0 3 5-2 5h-3" fill="none" stroke="#fce496" stroke-width="2"/>
    <path d="M49 54h15l-2 10H52z" fill="#fce496"/>
    <path d="M33 69h51v7H33z" fill="#8dbdd0"/><path d="M41 72h34" stroke="#14344e" stroke-dasharray="3 3"/>
    <path d="M50 13v-4h22v4" fill="#793d3e" stroke="#091726" stroke-width="2"/>
  {/if}
</svg>
