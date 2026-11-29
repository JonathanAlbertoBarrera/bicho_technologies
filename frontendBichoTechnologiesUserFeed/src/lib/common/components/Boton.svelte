<script lang="ts">
  import type { Snippet } from 'svelte';

  interface Props {
    variante?: 'primario' | 'secundario' | 'alerta' | 'destacado';
    tipo?: 'button' | 'submit' | 'reset';
    deshabilitado?: boolean;
    onclick?: () => void;
    children: Snippet;
  }

  let {
    variante = 'primario',
    tipo = 'button',
    deshabilitado = false,
    onclick,
    children
  }: Props = $props();
</script>

<button
  type={tipo}
  class="btn {variante}"
  disabled={deshabilitado}
  {onclick}
>
  {@render children()}
</button>

<style>
  .btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    border: 2px solid var(--bg-main);
    border-radius: 14px;
    padding: 10px 24px;
    font-size: 20px;
    cursor: pointer;
    user-select: none;
    transition: transform 0.12s ease, box-shadow 0.12s ease, background-color 0.15s ease;
  }

  /* 1. PRIMARIO */
  .primario {
    background-color: var(--accent-mint);
    color: var(--bg-main);
    box-shadow: 4px 4px 0px var(--brand-blue);
  }
  .primario:hover:not(:disabled) {
    box-shadow: 6px 6px 0px var(--accent-cyan);
  }

  /* 2. SECUNDARIO */
  .secundario {
    background-color: rgba(35, 119, 196, 0.15);
    color: var(--accent-cyan);
    border: 2px solid var(--accent-cyan);
    box-shadow: 4px 4px 0px var(--brand-blue);
  }
  .secundario:hover:not(:disabled) {
    background-color: rgba(76, 224, 229, 0.15);
    box-shadow: 6px 6px 0px var(--accent-mint);
  }

  /* 3. DESTACADO */
  .destacado {
    background-color: var(--highlight-yellow);
    color: var(--bg-main);
    box-shadow: 4px 4px 0px #071320;
  }
  .destacado:hover:not(:disabled) {
    box-shadow: 6px 6px 0px var(--accent-mint);
  }

  /* 4. ALERTA */
  .alerta {
    background-color: var(--alert-coral);
    color: var(--bg-main);
    box-shadow: 4px 4px 0px #071320;
  }
  .alerta:hover:not(:disabled) {
    box-shadow: 6px 6px 0px var(--highlight-yellow);
  }

  /* EFECTO TÁCTIL */
  .btn:hover:not(:disabled) {
    transform: translate(-2px, -2px);
  }

  .btn:active:not(:disabled) {
    transform: translate(2px, 2px);
    box-shadow: 1px 1px 0px var(--brand-blue);
  }

  .btn:disabled {
    opacity: 0.5;
    cursor: not-allowed;
    box-shadow: none;
  }
</style>
