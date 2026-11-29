<script lang="ts">
  import type { Snippet } from 'svelte';
  import Icono, { type NombreIcono } from './Icono.svelte';

  interface Props {
    titulo: string;
    subtitulo?: string;
    icono?: NombreIcono;
    acciones?: Snippet;
    children: Snippet;
  }

  let {
    titulo,
    subtitulo = '',
    icono,
    acciones,
    children
  }: Props = $props();
</script>

<section class="seccion-bloque">
  <header class="seccion-header">
    <div class="titulo-grupo">
      {#if icono}
        <div class="icono-caja">
          <Icono nombre={icono} size={24} color="var(--accent-mint)" />
        </div>
      {/if}
      <div>
        <h2>{titulo}</h2>
        {#if subtitulo}
          <p class="subtitulo">{subtitulo}</p>
        {/if}
      </div>
    </div>

    {#if acciones}
      <div class="seccion-acciones">
        {@render acciones()}
      </div>
    {/if}
  </header>

  <div class="seccion-cuerpo">
    {@render children()}
  </div>
</section>

<style>
  .seccion-bloque {
    background-color: var(--bg-card);
    border: 1.5px solid var(--border-subtle);
    border-radius: 18px;
    padding: 28px;
    box-shadow: 4px 4px 0px rgba(7, 19, 32, 0.65);
  }

  .seccion-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 16px;
    padding-bottom: 18px;
    margin-bottom: 24px;
    border-bottom: 1px solid rgba(106, 229, 201, 0.18);
    flex-wrap: wrap;
  }

  .titulo-grupo {
    display: flex;
    align-items: center;
    gap: 14px;
  }

  .icono-caja {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 44px;
    height: 44px;
    border-radius: 12px;
    background-color: rgba(15, 38, 62, 0.85);
    border: 1.5px solid var(--border-subtle);
  }

  h2 {
    margin: 0;
    font-size: 26px;
    color: var(--text-main);
  }

  .subtitulo {
    margin: 2px 0 0;
    font-size: 17px;
    color: var(--text-muted);
  }

  .seccion-acciones {
    display: flex;
    gap: 12px;
    align-items: center;
  }
</style>
