<script lang="ts">
  import type { Snippet } from 'svelte';

  interface Props {
    titulo?: string;
    subtitulo?: string;
    destacada?: boolean;
    children: Snippet;
  }

  let {
    titulo = '',
    subtitulo = '',
    destacada = false,
    children
  }: Props = $props();
</script>

<article class="tarjeta" class:destacada>
  {#if titulo || subtitulo}
    <header class="tarjeta-header">
      {#if titulo}
        <h3>{titulo}</h3>
      {/if}
      {#if subtitulo}
        <p class="subtitulo">{subtitulo}</p>
      {/if}
    </header>
  {/if}

  <div class="tarjeta-contenido">
    {@render children()}
  </div>
</article>

<style>
  .tarjeta {
    background-color: var(--bg-card);
    border: 1.5px solid var(--border-subtle);
    border-radius: 16px;
    padding: 24px;
    box-shadow: 4px 4px 0px rgba(7, 19, 32, 0.65);
    transition: border-color 0.15s ease, transform 0.15s ease;
  }

  .tarjeta.destacada {
    border-color: var(--accent-cyan);
    box-shadow: 4px 4px 0px var(--brand-blue);
  }

  .tarjeta-header {
    margin-bottom: 16px;
    padding-bottom: 12px;
    border-bottom: 1px solid rgba(106, 229, 201, 0.15);
  }

  h3 {
    margin: 0;
    font-size: 22px;
    color: var(--text-main);
  }

  .subtitulo {
    margin: 4px 0 0;
    font-size: 16px;
    color: var(--text-muted);
  }
</style>
