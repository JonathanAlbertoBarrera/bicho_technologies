<script lang="ts">
  import type { Snippet } from 'svelte';
  import { fade, scale } from 'svelte/transition';

  interface Props {
    abierto: boolean;
    titulo: string;
    alCerrar: () => void;
    children: Snippet;
    acciones?: Snippet;
  }

  let {
    abierto = $bindable(false),
    titulo,
    alCerrar,
    children,
    acciones
  }: Props = $props();
</script>

{#if abierto}
  <div class="fondo-modal" transition:fade={{ duration: 150 }} role="presentation">
    <div
      class="caja-modal"
      transition:scale={{ start: 0.95, duration: 180 }}
      role="dialog"
      aria-modal="true"
      aria-labelledby="modal-titulo"
    >
      <header class="modal-header">
        <h3 id="modal-titulo">{titulo}</h3>
        <button type="button" class="btn-cerrar" onclick={alCerrar} aria-label="Cerrar ventana">
          ×
        </button>
      </header>

      <div class="modal-cuerpo">
        {@render children()}
      </div>

      {#if acciones}
        <footer class="modal-footer">
          {@render acciones()}
        </footer>
      {/if}
    </div>
  </div>
{/if}

<style>
  .fondo-modal {
    position: fixed;
    inset: 0;
    z-index: 900;
    background-color: rgba(7, 19, 32, 0.78);
    backdrop-filter: blur(4px);
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 20px;
  }

  .caja-modal {
    width: 100%;
    max-width: 480px;
    background-color: var(--bg-main);
    border: 2px solid var(--accent-cyan);
    border-radius: 18px;
    box-shadow: 6px 6px 0px var(--brand-blue);
    overflow: hidden;
    text-align: left;
  }

  .modal-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 18px 24px;
    border-bottom: 1px solid var(--border-subtle);
  }

  h3 {
    margin: 0;
    font-size: 24px;
    color: var(--accent-mint);
  }

  .btn-cerrar {
    background: none;
    border: none;
    color: var(--text-muted);
    font-size: 28px;
    line-height: 1;
    cursor: pointer;
  }

  .btn-cerrar:hover {
    color: var(--alert-coral);
  }

  .modal-cuerpo {
    padding: 24px;
    color: var(--text-main);
    font-size: 19px;
  }

  .modal-footer {
    display: flex;
    justify-content: flex-end;
    gap: 12px;
    padding: 16px 24px;
    background-color: rgba(35, 119, 196, 0.08);
    border-top: 1px solid var(--border-subtle);
  }
</style>
