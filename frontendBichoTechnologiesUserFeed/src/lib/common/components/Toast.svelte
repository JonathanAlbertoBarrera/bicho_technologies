<script lang="ts">
  import { fly } from 'svelte/transition';

  interface Props {
    mensaje: string;
    tipo?: 'exito' | 'error' | 'info';
    visible?: boolean;
    duracion?: number;
    alCerrar?: () => void;
  }

  let {
    mensaje,
    tipo = 'info',
    visible = $bindable(false),
    duracion = 3500,
    alCerrar
  }: Props = $props();

  $effect(() => {
    if (visible && duracion > 0) {
      const timer = setTimeout(() => {
        visible = false;
        alCerrar?.();
      }, duracion);
      return () => clearTimeout(timer);
    }
  });

  function cerrarManual() {
    visible = false;
    alCerrar?.();
  }
</script>

{#if visible}
  <div
    class="toast {tipo}"
    role="status"
    aria-live="polite"
    transition:fly={{ y: 24, duration: 220 }}
  >
    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
      {#if tipo === 'exito'}
        <path d="M20 6L9 17l-5-5" />
      {:else if tipo === 'error'}
        <circle cx="12" cy="12" r="9" />
        <path d="M12 8v4M12 16h.01" />
      {:else}
        <circle cx="12" cy="12" r="9" />
        <path d="M12 16v-4M12 8h.01" />
      {/if}
    </svg>

    <span class="texto">{mensaje}</span>

    <button type="button" class="cerrar" onclick={cerrarManual} aria-label="Cerrar notificación">
      ×
    </button>
  </div>
{/if}

<style>
  .toast {
    position: fixed;
    bottom: 24px;
    right: 24px;
    z-index: 1000;
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px 18px;
    background-color: var(--bg-main);
    border: 2px solid var(--accent-cyan);
    border-radius: 14px;
    box-shadow: 4px 4px 0px var(--brand-blue);
    color: var(--text-main);
    font-size: 18px;
    max-width: 380px;
  }

  .toast.exito {
    border-color: var(--accent-mint);
    color: var(--accent-mint);
  }

  .toast.error {
    border-color: var(--alert-coral);
    color: var(--alert-coral);
    box-shadow: 4px 4px 0px #071320;
  }

  .texto {
    color: var(--text-main);
    flex: 1;
  }

  .cerrar {
    background: none;
    border: none;
    color: var(--text-muted);
    font-size: 24px;
    line-height: 1;
    cursor: pointer;
    padding: 0 4px;
  }

  .cerrar:hover {
    color: var(--text-main);
  }
</style>
