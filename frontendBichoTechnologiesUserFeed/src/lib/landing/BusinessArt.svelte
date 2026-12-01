<script lang="ts">
  import type { BusinessId } from './businesses';
  let { kind }: { kind: BusinessId | 'objetivo' | 'muestra' | 'analisis' | 'hallazgos' } = $props();
</script>

<svg viewBox="0 0 120 88" aria-hidden="true" fill="none" stroke-linejoin="round" stroke-linecap="round">
  {#if kind === 'tienda'}
    <ellipse cx="60" cy="76" rx="46" ry="5" fill="#091726"/>
    <path d="M25 41h70v34H25z" fill="#244768" stroke="#5fc9c2" stroke-width="2"/>
    <path d="M22 43l10-21h56l10 21z" fill="#6ae5c9"/>
    <path d="M29 40l8-16m4 16l5-16m9 16V24m10 16V24m10 16l-5-16m17 16l-8-16" stroke="#1b6384" stroke-width="4"/>
    <path d="M31 51h30v17H31zm38 0h16v24H69z" fill="#0f2940" stroke="#72bcd0" stroke-width="2"/>
    <path d="M36 57h19m-19 5h15" stroke="#fce496" stroke-width="2"/>
    <rect x="47" y="14" width="26" height="9" rx="3" fill="#fce496"/>
  {:else if kind === 'restaurante'}
    <ellipse cx="60" cy="74" rx="44" ry="6" fill="#091726"/>
    <path d="M24 64h72l-6 8H30z" fill="#ffa18c"/>
    <path d="M32 61a28 28 0 0 1 56 0z" fill="#d88775" stroke="#fce496" stroke-width="2"/>
    <path d="M40 53a22 22 0 0 1 13-12m7-7v-5m-5 0h10" stroke="#fce496" stroke-width="3"/>
    <path d="M28 30v17m-5-17v13c0 5 10 5 10 0V30m-5 17v10m66-26v25m0-25c-6 9-7 15 0 15" stroke="#6ae5c9" stroke-width="2"/>
  {:else if kind === 'hotel'}
    <ellipse cx="60" cy="77" rx="44" ry="5" fill="#091726"/>
    <path d="M31 26h58v50H31z" fill="#2c6d78" stroke="#6ae5c9" stroke-width="2"/>
    <path d="M28 26h64l-8-9H36z" fill="#80d0bf"/>
    <path d="M42 34h9v10h-9zm15 0h9v10h-9zm15 0h9v10h-9zM42 50h9v10h-9zm30 0h9v10h-9z" fill="#fce496"/>
    <path d="M54 76V55h14v21M20 73c2-9 6-13 11-13m58 3c5 0 10 4 12 10" stroke="#6ae5c9" stroke-width="3"/>
  {:else if kind === 'gimnasio'}
    <path d="M21 70h78" stroke="#295a77" stroke-width="5"/>
    <g transform="rotate(-18 60 47)">
      <rect x="28" y="43" width="64" height="8" rx="4" fill="#b2d3dc"/>
      <rect x="30" y="27" width="13" height="40" rx="4" fill="#6ae5c9"/>
      <rect x="20" y="35" width="12" height="24" rx="3" fill="#2878a4"/>
      <rect x="77" y="27" width="13" height="40" rx="4" fill="#6ae5c9"/>
      <rect x="88" y="35" width="12" height="24" rx="3" fill="#2878a4"/>
    </g>
    <path d="M77 18l6-7m7 10l11-2m-18 9l8 3" stroke="#fce496" stroke-width="2"/>
  {:else if kind === 'eventos'}
    <path d="M20 69h80v8H20z" fill="#70639f"/>
    <path d="M26 24h68v45H26z" fill="#233354" stroke="#aaa3d2" stroke-width="2"/>
    <path d="M26 25h23c-3 23-8 24-23 28zm68 0H71c3 23 8 24 23 28z" fill="#ad79b7" stroke="#e0add8" stroke-width="2"/>
    <path d="M60 27v8m-13 12l-3-5m30 0l-3 5" stroke="#fce496" stroke-width="2"/>
    <path d="M43 68h34l-5-11H48z" fill="#6ae5c9"/><path d="M64 56V44m-4 1 4-3 4 3" stroke="#fce496" stroke-width="2"/>
  {:else}
    <path d="M8 73 60 85l52-12-52-13z" fill="#112b45" stroke="#255676"/>
    {#if kind === 'objetivo'}
      <rect x="43" y="10" width="34" height="20" rx="5" fill="#225878" stroke="#4ce0e5"/>
      <path d="m52 29-5 5 1-5m20 0 5 5-1-5" fill="#225878" stroke="#4ce0e5"/>
      <path class="trace" d="M49 17h22m-22 6h14" stroke="#fce496" stroke-width="1.5"/>
      <path d="M18 57h22v13H18zm62 0h22v13H80z" fill="#305875"/>
      <path d="M17 65v12m22-12v9m42-9v9m21-9v12" stroke="#5f92a5" stroke-width="2"/>
      <path d="M25 58V47q3-10 12-5l7 12-5 5z" fill="#50bca8" stroke="#0c3047" stroke-width="1.5"/>
      <path d="M79 57l4-11q4-8 12-3l5 16z" fill="#7974bc" stroke="#0c3047" stroke-width="1.5"/>
      <circle cx="34" cy="35" r="7" fill="#ecab82"/>
      <path d="M28 36c-4-9 8-13 13-7l-3 3-8 1z" fill="#3e3142"/>
      <circle cx="87" cy="36" r="7" fill="#c88468"/>
      <path d="M80 34c1-9 14-10 15 1l-5-1-3-4-6 5z" fill="#342a43"/>
      <path d="M50 63v14m21-14v14" stroke="#9f6546" stroke-width="3"/>
      <ellipse cx="60" cy="60" rx="25" ry="10" fill="#cb9365" stroke="#f3c69a" stroke-width="1.5"/>
      <path d="m48 57 12-4 11 6-12 5z" fill="#fff0bf"/>
      <path d="m53 57 7-2m-5 4 6-2" stroke="#346679"/>
      <path class="gesture" d="m38 49 7 5 8-5" stroke="#ecab82" stroke-width="3"/>
      <path d="m82 49-7 6-7 1" stroke="#c88468" stroke-width="3"/>
    {:else if kind === 'muestra'}
      <path d="M65 14h47v33H65z" fill="#d8e7d8" stroke="#59b8b1" stroke-width="2"/>
      <path d="M68 45h41m-39 3-3 21m41-21 3 21" stroke="#477891" stroke-width="2"/>
      <path class="trace" d="M73 23h13v8H73zm22 12h10v6H95zM86 27h9v8m5-12h5m-32 15h12" stroke="#26766b" stroke-width="1.5"/>
      <path d="M81 61l2-14q10-6 15 3l4 12z" fill="#997fc3"/>
      <circle cx="90" cy="42" r="6" fill="#e0a17b"/>
      <path d="M84 41c1-9 11-9 12 0l-6-2z" fill="#433550"/>
      <path class="gesture" d="m94 49 6-9 3-7" stroke="#e0a17b" stroke-width="3"/>
      <path d="M11 61h65v9H11z" fill="#c18b61"/>
      <path d="M17 70v10m53-10v10" stroke="#a87556" stroke-width="2.5"/>
      <path d="M24 39h24v17H24zm27 6h20v14H51z" fill="#214662" stroke="#4ce0e5" stroke-width="1.5"/>
      <path d="M29 44h14m-14 4h9m17 2h10" stroke="#6ae5c9" stroke-width="1.4"/>
      <path d="M36 56v5m25-2v3" stroke="#8baaaf" stroke-width="2"/>
      <path d="M8 71V55q5-5 13-2l6 10-6 10z" fill="#308e8b"/>
      <circle cx="15" cy="47" r="6" fill="#b97b63"/>
      <path d="M9 47c0-8 11-9 12-1l-4-3z" fill="#342f49"/>
      <path d="m19 57 8 8 6-1" stroke="#b97b63" stroke-width="3"/>
    {:else if kind === 'analisis'}
      <path d="M9 33h25v37H9z" fill="#1e4967" stroke="#579ab3" stroke-width="1.5"/>
      <path d="M13 40h17m-17 8h17m-17 8h17m-17 8h17" stroke="#90c2c9"/>
      <circle class="signal-dot" cx="27" cy="40" r="1.6" fill="#6ae5c9"/>
      <circle class="signal-dot later" cx="27" cy="56" r="1.6" fill="#6ae5c9"/>
      <path class="data-flow" d="M35 46h8l5-9h7M35 61h11l5-8h5" stroke="#6ae5c9" stroke-width="1.8"/>
      <path d="M53 19h58v49H53z" fill="#163951" stroke="#4ce0e5" stroke-width="2"/>
      <path d="M54 29h56" stroke="#457f9b" stroke-width="2"/>
      <circle cx="60" cy="24" r="1.5" fill="#ff8882"/><circle cx="65" cy="24" r="1.5" fill="#fce496"/>
      <path d="M66 68v8m29-8v8m-35 2h41" stroke="#6b9dac" stroke-width="2"/>
      <path class="graph-bars" d="M65 58v-9m9 9V43m9 15V47m9 11V38m9 20V34" stroke="#6ae5c9" stroke-width="4"/>
      <path class="trace" d="m62 46 13-9 8 4 10-8 9-2" stroke="#fce496" stroke-width="1.5"/>
    {:else}
      <path d="M39 15h70v39H39z" fill="#1b4963" stroke="#6ae5c9" stroke-width="2"/>
      <path d="M74 54v13m-9 2h18" stroke="#71a4b3" stroke-width="2"/>
      <path d="M48 24h22m-22 6h15" stroke="#fce496" stroke-width="2"/>
      <path d="M50 43h15m-15 5h11" stroke="#b3d4d8" stroke-width="1.5"/>
      <path d="M78 45v-6m8 6V34m8 11V29m8 16V26" stroke="#6ae5c9" stroke-width="3"/>
      <path class="trace" d="m76 39 10-7 7 1 9-8" stroke="#fce496" stroke-width="1.3"/>
      <path d="M13 72V51q3-9 11-8l10 6v23z" fill="#48ab9c" stroke="#13374b" stroke-width="1.4"/>
      <circle cx="23" cy="36" r="7" fill="#d49370"/>
      <path d="M16 37c-2-9 12-13 14-5l-8 1z" fill="#343248"/>
      <path class="gesture" d="m31 50 9-7 5-10" stroke="#d49370" stroke-width="3"/>
      <path d="m44 34 9-8" stroke="#fce496" stroke-width="1.2"/>
      <path d="M45 78q2-10 11-11 9 1 11 11m4 1q3-9 12-10 8 1 10 10m3 0q2-7 8-8 9 1 10 8" fill="#437095" stroke="#163951"/>
      <circle cx="56" cy="64" r="5" fill="#e1ad8b"/><circle cx="83" cy="65" r="5" fill="#bc826b"/><circle cx="104" cy="67" r="4" fill="#e1ad8b"/>
    {/if}
  {/if}
</svg>

<style>
  svg { display: block; width: 100%; height: auto; }
  .trace { stroke-dasharray: 90; animation: draw .9s ease-out both; }
  .gesture { transform-box: fill-box; transform-origin: center; animation: gesture .85s ease-in-out 2; }
  .signal-dot { animation: indicator .75s ease-in-out 3; }
  .signal-dot.later { animation-delay: .2s; }
  .data-flow { stroke-dasharray: 4 3; animation: data-flow .65s linear 4; }
  .graph-bars { animation: graph .72s ease-out both; transform-origin: center bottom; transform-box: fill-box; }
  @keyframes gesture { 50% { transform: rotate(-8deg); } }
  @keyframes indicator { 50% { opacity: .3; } }
  @keyframes data-flow { to { stroke-dashoffset: -7; } }
  @keyframes graph { from { transform: scaleY(.18); } }
  @keyframes draw { from { stroke-dashoffset: 90; } }
  @media (prefers-reduced-motion: reduce) { .gesture, .signal-dot, .data-flow, .graph-bars, .trace { animation: none; } }
</style>
