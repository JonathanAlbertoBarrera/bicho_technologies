<script lang="ts">
  import { onMount } from 'svelte';
  import Spinner from '../common/components/BichoSpinner.svelte';
  import type { Answers, ZoneId } from './retail-demo';
  import type { BusinessId, Station } from './businesses';

  let { selected, select, interact, phoneOpen, completed, zones, business }: {
    selected: ZoneId;
    business: BusinessId;
    zones: readonly Station[];
    select: (id: ZoneId) => void;
    interact: (id: ZoneId) => void;
    phoneOpen: boolean;
    completed: Partial<Record<ZoneId, Answers>>;
  } = $props();
  let host: HTMLDivElement;
  let viewport: HTMLDivElement;
  let scene: Awaited<ReturnType<typeof import('./store-scene')['mountStore']>> | undefined;
  let status = $state<'loading' | 'ready' | 'fallback'>('loading');
  let nearby = $state<ZoneId | null>(null);
  const current = $derived(zones.find((zone) => zone.id === (status === 'ready' ? nearby : selected)));
  const destination = $derived(zones.find((zone) => zone.id === selected)!);
  const movement: Record<string, [number, number]> = {
    arrowup: [0, -1], arrowdown: [0, 1], arrowleft: [-1, 0], arrowright: [1, 0],
    w: [0, -1], s: [0, 1], a: [-1, 0], d: [1, 0],
  };
  const buttons = [
    { label: 'Avanzar', symbol: '↑', direction: movement.w },
    { label: 'Izquierda', symbol: '←', direction: movement.a },
    { label: 'Retroceder', symbol: '↓', direction: movement.s },
    { label: 'Derecha', symbol: '→', direction: movement.d },
  ];
  let hold: ReturnType<typeof setInterval> | undefined;

  function stop() {
    clearInterval(hold);
    scene?.stopWalking();
  }

  function start(event: PointerEvent, direction: [number, number]) {
    if (event.button !== 0) return;
    const button = event.currentTarget as HTMLButtonElement;
    button.setPointerCapture(event.pointerId);
    stop();
    hold = setInterval(() => scene?.move(...direction, 0.13), 55);
    scene?.move(...direction);
  }

  function jump(id: ZoneId) {
    select(id);
    if (status === 'ready') scene?.focus(id);
    if (!completed[id]) {
      stop();
      interact(id);
    }
  }

  export function focusControls() {
    viewport.focus({ preventScroll: true });
  }

  function walk(event: KeyboardEvent) {
    if (status !== 'ready' || phoneOpen || event.altKey || event.ctrlKey || event.metaKey) return;
    const direction = movement[event.key.toLowerCase()];
    if (direction) {
      event.preventDefault();
      scene?.move(...direction);
    }
  }

  onMount(() => {
    let cancelled = false;
    if (!('WebGL2RenderingContext' in window)) {
      status = 'fallback';
      return;
    }

    import('./store-scene').then(({ mountStore }) => {
      if (cancelled) return;
      scene = mountStore(host, business, zones, () => { status = 'fallback'; stop(); }, (id) => {
        if (id === nearby) return;
        nearby = id;
        if (id) {
          select(id);
          if (!completed[id]) {
            stop();
            interact(id);
          }
        }
      });
      status = 'ready';
      scene.focus(selected, false);
    }).catch(() => {
      if (!cancelled) status = 'fallback';
    });

    return () => {
      cancelled = true;
      stop();
      scene?.dispose();
    };
  });

  $effect(() => {
    if (status === 'ready') scene?.phone(phoneOpen);
  });
</script>

<!-- svelte-ignore a11y_no_noninteractive_tabindex, a11y_no_noninteractive_element_interactions (The 3D viewport receives keyboard input for the avatar.) -->
<div class="viewport" bind:this={viewport} class:ready={status === 'ready'} role="application" aria-label="Recorrido 3D" aria-describedby="movement-hint" tabindex={status === 'ready' ? 0 : -1} onkeydown={walk} onkeyup={stop}>
  <div class="world" bind:this={host} aria-hidden="true"></div>
  {#if status === 'loading'}
    <div class="loading"><Spinner size={72} mensaje="Cargando vista 3D…" /></div>
  {:else if status === 'fallback'}
    <div class="floorplan" aria-label="Plano de la sucursal">
      <div class="aisle"></div><div class="aisle"></div>
    </div>
  {/if}

  <div class="pins" class:static-pins={status !== 'ready'} hidden={status === 'loading'}>
    {#each zones as zone, index (zone.id)}
      <button
        class="pin"
        class:active={selected === zone.id}
        data-zone={zone.id}
        style:--pin={zone.color}
        aria-pressed={selected === zone.id}
        onclick={() => jump(zone.id)}
      ><span>{completed[zone.id] ? '✓' : index + 1}</span>{zone.name}</button>
    {/each}
  </div>

  {#if status === 'ready'}
    <div class="walk" aria-label="Mover al personaje" role="group">
      {#each buttons as button (button.label)}
        <button aria-label={button.label}
          onpointerdown={(event) => start(event, button.direction)}
          onlostpointercapture={stop}
          onclick={(event) => {
            if (event.detail === 0) {
              scene?.move(...button.direction);
              scene?.stopWalking();
            }
          }}>{button.symbol}</button>
      {/each}
    </div>
    <div class="controls" aria-label="Controles de cámara">
      <button aria-label="Girar a la izquierda" onclick={() => scene?.rotate(-1)}>↶</button>
      <button aria-label="Girar a la derecha" onclick={() => scene?.rotate(1)}>↷</button>
      <button aria-label="Acercar" onclick={() => scene?.zoom(0.85)}>+</button>
      <button aria-label="Alejar" onclick={() => scene?.zoom(1.18)}>−</button>
      <button class="reset" aria-label="Restablecer vista" onclick={() => scene?.reset()}>⟲</button>
    </div>
  {/if}
  <div class="guide" hidden={status === 'loading'}>
    <span class="hint" id="movement-hint">
      {status === 'ready' ? 'Camina hasta el círculo · Arrastra para girar' : status === 'loading' ? 'Cargando vista 3D…' : 'Toca un punto del plano'}
    </span>
    {#if current && completed[current.id]}
      <strong>{current.name} · Completada</strong>
    {:else if status === 'ready'}
      <strong>{destination.name}</strong>
    {/if}
  </div>
</div>

<style>
  .viewport { position: relative; min-height: 390px; height: clamp(390px, 42vw, 600px); overflow: hidden; isolation: isolate; background: radial-gradient(ellipse at 45% 35%, #d7e9ed, #83a8bb); }
  .world, .pins { position: absolute; inset: 0; }
  .world { visibility: hidden; }
  .ready .world { visibility: visible; }
  .world :global(canvas) { display: block; width: 100%; height: 100%; touch-action: pan-y; }
  .pins { pointer-events: none; }
  .loading { position: absolute; inset: 0; display: grid; place-items: center; color: var(--text-main); background: var(--bg-sunken); }
  [hidden] { display: none !important; }
  .pin { position: absolute; transform: translate(-50%, -100%); width: max-content; max-width: 146px; text-align: left; line-height: 1.05; pointer-events: auto; display: flex; align-items: center; gap: 6px; padding: 5px 9px 5px 5px; border: 1px solid var(--border-subtle); border-radius: 15px; background: var(--bg-sunken); color: var(--text-main); font-size: .91rem; box-shadow: 0 4px 12px #112b2b35; }
  .pin.active { background: var(--pin); color: #112b24; border-color: #112b24; z-index: 1; }
  .pin span { display: grid; place-items: center; flex: 0 0 21px; height: 21px; border-radius: 50%; background: var(--pin); color: #112b24; }
  .pin.active span { background: #112b24; color: var(--pin); }
  .controls { position: absolute; right: 10px; top: 10px; display: flex; gap: 3px; }
  .controls button, .walk button { border: 1px solid var(--border-subtle); border-radius: 8px; width: 32px; height: 32px; background: var(--bg-sunken); color: var(--text-main); cursor: pointer; }
  .walk { position: absolute; left: max(10px, env(safe-area-inset-left)); bottom: 12px; display: grid; grid-template-columns: repeat(3, 49px); gap: 4px; }
  .walk button { width: 49px; height: 49px; touch-action: none; border: 2px solid var(--accent-mint); border-radius: 12px; font-size: 1.55rem; box-shadow: 0 3px 0 #0d2136a0; }
  .walk button:first-child { grid-column: 2; grid-row: 1; }
  .walk button:nth-child(2) { grid-column: 1; grid-row: 2; }
  .walk button:nth-child(3) { grid-column: 2; grid-row: 2; }
  .walk button:nth-child(4) { grid-column: 3; grid-row: 2; }
  .walk button:active { background: var(--brand-blue); }
  .guide { position: absolute; right: 10px; bottom: 12px; max-width: calc(100% - 176px); display: grid; gap: 3px; border-radius: 10px; padding: 6px 10px; background: var(--bg-sunken); color: var(--text-main); pointer-events: none; font-size: .91rem; line-height: 1.2; }
  .guide strong { color: var(--accent-mint); font-weight: 400; }
  @media (max-width: 760px) {
    .viewport { min-height: 430px; height: min(64svh, 520px); }
    .controls button { width: 38px; height: 38px; }
    .pin { min-height: 38px; max-width: 120px; font-size: .84rem; }
  }
  .floorplan { position: absolute; inset: 12% 14% 20%; overflow: hidden; border: 10px solid #32554b; border-radius: 14px; background: repeating-linear-gradient(90deg,#cca379 0 16px,#d7af88 17px 33px); box-shadow: 0 18px 28px #283e3b40; display: flex; justify-content: center; gap: 18%; padding-top: 12%; }
  .aisle { width: 14%; height: 75%; background: repeating-linear-gradient(#2e786d 0 13px,#e4ddbc 14px 27px); border: 4px solid #284d44; border-radius: 5px; }
  .static-pins .pin:nth-child(1) { top: 56% !important; left: 59% !important; }
  .static-pins .pin:nth-child(2) { top: 35% !important; left: 34% !important; }
  .static-pins .pin:nth-child(3) { top: 77% !important; left: 70% !important; }
</style>
