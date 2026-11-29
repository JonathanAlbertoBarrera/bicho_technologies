<script lang="ts">
  export type NombreIcono =

    | 'inicio' | 'menu' | 'cerrar' | 'buscar' | 'filtrar' | 'config' | 'usuario' | 'notificacion'
    | 'agregar' | 'editar' | 'eliminar' | 'guardar' | 'descargar' | 'subir' | 'sincronizar'
    | 'datos' | 'retail' | 'tendencia' | 'almacen' | 'calendario'
    | 'check' | 'alerta' | 'info' | 'flechaDerecha';

  interface Props {
    nombre: NombreIcono;
    size?: number;
    color?: string;
    animado?: boolean;
  }

  let { nombre, size = 24, color = 'currentColor', animado = true }: Props = $props();
</script>

<svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke={color} stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" class="icono-bicho" class:animado>
  {#if nombre === 'inicio'}
    <rect x="4" y="4" width="7" height="9" rx="2.5" fill="var(--brand-blue)" fill-opacity="0.35" />
    <rect x="14" y="4" width="6" height="5" rx="2" /><rect x="14" y="12" width="6" height="8" rx="2.5" fill="var(--brand-blue)" fill-opacity="0.35" /><rect x="4" y="16" width="7" height="4" rx="2" />
    <circle class="nodo" cx="17" cy="6.5" r="1.2" fill="var(--highlight-yellow)" stroke="none" />
  {/if}
  {#if nombre === 'menu'}
    <path d="M4 7h11M4 12h16M8 17h12" />
    <circle class="nodo" cx="19" cy="7" r="1.6" fill="var(--highlight-yellow)" stroke="none" />
    <circle class="nodo" cx="4.5" cy="17" r="1.6" fill="var(--accent-cyan)" stroke="none" />
  {/if}
  {#if nombre === 'cerrar'}
    <path d="M17.5 6.5L6.5 17.5M6.5 6.5L10.5 10.5M13.5 13.5L17.5 17.5" />
    <circle class="nodo" cx="12" cy="12" r="1.5" fill="var(--alert-coral)" stroke="none" />
  {/if}
  {#if nombre === 'buscar'}
    <circle cx="10.5" cy="10.5" r="6.5" fill="var(--brand-blue)" fill-opacity="0.35" />
    <path d="M15.5 15.5L20 20" stroke-width="2.6" /><path d="M8 8.5a3.5 3.5 0 0 1 4 0" stroke="var(--accent-cyan)" />
    <circle class="nodo" cx="19.5" cy="19.5" r="1.6" fill="var(--highlight-yellow)" stroke="none" />
  {/if}
  {#if nombre === 'filtrar'}
    <path d="M3 5h18l-6.5 7.5v5.5l-5 2v-7.5L3 5z" fill="var(--brand-blue)" fill-opacity="0.35" />
    <circle class="nodo" cx="12" cy="8.5" r="1.6" fill="var(--highlight-yellow)" stroke="none" />
  {/if}
  {#if nombre === 'config'}
    <g class="girar">
      <circle cx="12" cy="12" r="4" fill="var(--brand-blue)" fill-opacity="0.4" />
      <path d="M12 2.5v2.5M12 19v2.5M4.5 12H2.5M21.5 12h-2M6.2 6.2L4.8 4.8M19.2 19.2l-1.4-1.4M17.8 6.2l1.4-1.4M4.8 19.2l1.4-1.4" />
      <circle class="nodo" cx="12" cy="12" r="1.5" fill="var(--highlight-yellow)" stroke="none" />
    </g>
  {/if}
  {#if nombre === 'usuario'}
    <circle cx="12" cy="8" r="3.8" fill="var(--brand-blue)" fill-opacity="0.4" />
    <path d="M5 19.5c0-3.5 3.1-5.5 7-5.5s7 2 7 5.5" />
    <circle class="nodo" cx="16.5" cy="6.5" r="1.6" fill="var(--highlight-yellow)" stroke="none" />
  {/if}
  {#if nombre === 'notificacion'}
    <g class="campana">
      <path d="M18 8.5a6 6 0 0 0-12 0c0 6.5-2.5 8.5-2.5 8.5h17s-2.5-2-2.5-8.5" fill="var(--brand-blue)" fill-opacity="0.35" />
      <path d="M10 20.5a2.2 2.2 0 0 0 4 0" />
      <circle class="nodo" cx="17.5" cy="5.5" r="2.3" fill="var(--alert-coral)" stroke="none" />
    </g>
  {/if}
  {#if nombre === 'agregar'}
    <rect x="3.5" y="3.5" width="17" height="17" rx="5" fill="var(--brand-blue)" fill-opacity="0.35" />
    <path d="M12 8v8M8 12h8" /><circle class="nodo" cx="17.5" cy="6.5" r="1.4" fill="var(--highlight-yellow)" stroke="none" />
  {/if}
  {#if nombre === 'editar'}
    <path d="M15.5 4.5l4 4L8.5 19.5H4.5v-4L15.5 4.5z" fill="var(--brand-blue)" fill-opacity="0.35" />
    <path d="M13.5 6.5l4 4" /><circle class="nodo" cx="19" cy="19" r="1.6" fill="var(--highlight-yellow)" stroke="none" />
  {/if}
  {#if nombre === 'eliminar'}
    <path d="M5 7.5h14M9.5 7.5V5a1 1 0 0 1 1-1h3a1 1 0 0 1 1 1v2.5" />
    <path d="M6.5 7.5l1 11.5a2 2 0 0 0 2 1.8h5a2 2 0 0 0 2-1.8l1-11.5" fill="var(--alert-coral)" fill-opacity="0.2" />
    <path d="M10.5 11.5v5M13.5 11.5v5" stroke="var(--alert-coral)" />
  {/if}
  {#if nombre === 'guardar'}
    <path d="M5 4h11l3 3v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z" fill="var(--brand-blue)" fill-opacity="0.35" />
    <path d="M8 4v4h6V4" /><circle class="nodo" cx="12" cy="14.5" r="2.2" fill="var(--highlight-yellow)" stroke="none" />
  {/if}

  {#if nombre === 'descargar'}
    <path d="M4 15v3a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-3" fill="var(--brand-blue)" fill-opacity="0.3" />
    <path class="bajar" d="M12 4v11m0 0l-3.5-3.5M12 15l3.5-3.5" />
    <circle class="nodo" cx="12" cy="4" r="1.5" fill="var(--highlight-yellow)" stroke="none" />
  {/if}
  {#if nombre === 'subir'}
    <path d="M4 15v3a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-3" fill="var(--brand-blue)" fill-opacity="0.3" />
    <path class="subir" d="M12 15V4m0 0L8.5 7.5M12 4l3.5 3.5" />
    <circle class="nodo" cx="12" cy="15.5" r="1.5" fill="var(--highlight-yellow)" stroke="none" />
  {/if}
  {#if nombre === 'sincronizar'}
    <g class="girar">
      <path d="M20 11a8 8 0 0 0-13.5-5.5L4 8M4 4v4h4M4 13a8 8 0 0 0 13.5 5.5L20 16M20 20v-4h-4" />
      <circle class="nodo" cx="12" cy="12" r="2" fill="var(--highlight-yellow)" stroke="none" />
    </g>
  {/if}
  {#if nombre === 'datos'}
    <ellipse cx="12" cy="5.5" rx="7.5" ry="2.8" fill="var(--brand-blue)" fill-opacity="0.45" />
    <path d="M4.5 5.5v13c0 1.55 3.36 2.8 7.5 2.8s7.5-1.25 7.5-2.8v-13" fill="var(--brand-blue)" fill-opacity="0.2" />
    <path d="M4.5 12c0 1.55 3.36 2.8 7.5 2.8s7.5-1.25 7.5-2.8" />
    <circle class="nodo" cx="15.5" cy="9" r="1.3" fill="var(--highlight-yellow)" stroke="none" />
    <circle class="nodo" cx="15.5" cy="15.5" r="1.3" fill="var(--accent-cyan)" stroke="none" />
  {/if}
  {#if nombre === 'retail'}
    <path d="M4 9.5h16v9.5a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 19V9.5z" fill="var(--brand-blue)" fill-opacity="0.3" />
    <path d="M3 9.5l1.5-5h15l1.5 5M3 9.5a3 3 0 0 0 6 0 3 3 0 0 0 6 0 3 3 0 0 0 6 0" />
    <rect x="9.5" y="14" width="5" height="6.5" rx="1" fill="var(--accent-cyan)" fill-opacity="0.4" />
    <circle class="nodo" cx="17" cy="13.5" r="1.3" fill="var(--highlight-yellow)" stroke="none" />
  {/if}
  {#if nombre === 'tendencia'}
    <path d="M4 19h16" />
    <rect x="5.5" y="13" width="3" height="6" rx="1" fill="var(--brand-blue)" fill-opacity="0.4" stroke="none" />
    <rect x="10.5" y="10" width="3" height="9" rx="1" fill="var(--brand-blue)" fill-opacity="0.4" stroke="none" />
    <rect x="15.5" y="7" width="3" height="12" rx="1" fill="var(--brand-blue)" fill-opacity="0.4" stroke="none" />
    <path d="M5 11l5-3 4 2 5-5" stroke="var(--accent-cyan)" />
    <circle class="nodo" cx="19" cy="5" r="2.2" fill="var(--highlight-yellow)" stroke="none" />
  {/if}
  {#if nombre === 'almacen'}
    <path d="M12 3.5l7.5 4.2v8.6L12 20.5l-7.5-4.2V7.7L12 3.5z" fill="var(--brand-blue)" fill-opacity="0.35" />
    <path d="M12 12l7.5-4.3M12 12v8.5M12 12L4.5 7.7" />
    <circle class="nodo" cx="12" cy="12" r="2" fill="var(--highlight-yellow)" stroke="none" />
  {/if}
  {#if nombre === 'calendario'}
    <rect x="3.5" y="5.5" width="17" height="15" rx="3" fill="var(--brand-blue)" fill-opacity="0.3" />
    <path d="M16 3.5v4M8 3.5v4M3.5 10.5h17" />
    <circle class="nodo" cx="9" cy="15" r="1.6" fill="var(--highlight-yellow)" stroke="none" />
    <circle class="nodo" cx="15" cy="15" r="1.6" fill="var(--accent-cyan)" stroke="none" />
  {/if}
  {#if nombre === 'check'}
    <circle cx="12" cy="12" r="8.5" fill="var(--brand-blue)" fill-opacity="0.35" />
    <path d="M8.5 12.2l2.5 2.5 5-5" stroke-width="2.5" />
    <circle class="nodo" cx="17.5" cy="6.5" r="1.5" fill="var(--highlight-yellow)" stroke="none" />
  {/if}
  {#if nombre === 'alerta'}
    <path d="M10.3 4.3L2.8 17.5a2 2 0 0 0 1.7 3h15a2 2 0 0 0 1.7-3L13.7 4.3a2 2 0 0 0-3.4 0z" fill="var(--alert-coral)" fill-opacity="0.25" stroke="var(--alert-coral)" />
    <path d="M12 9.5v4" stroke="var(--alert-coral)" /><circle class="nodo" cx="12" cy="17" r="1.4" fill="var(--highlight-yellow)" stroke="none" />
  {/if}
  {#if nombre === 'info'}
    <circle cx="12" cy="12" r="8.5" fill="var(--brand-blue)" fill-opacity="0.35" stroke="var(--accent-cyan)" />
    <path d="M12 16v-4.5" stroke="var(--accent-cyan)" /><circle class="nodo" cx="12" cy="8" r="1.5" fill="var(--highlight-yellow)" stroke="none" />
  {/if}
  {#if nombre === 'flechaDerecha'}
    <circle class="nodo" cx="4.5" cy="12" r="1.5" fill="var(--highlight-yellow)" stroke="none" />
    <path class="avanzar" d="M8.5 12h11m-5-5l5 5-5 5" />
  {/if}
</svg>

<style>
  .icono-bicho {
    display: inline-block;
    vertical-align: middle;
    flex-shrink: 0;
    overflow: visible;
    transition: transform 0.2s cubic-bezier(0.34, 1.56, 0.64, 1);
  }
  .nodo, .girar, .campana, .bajar, .subir, .avanzar {
    transform-box: fill-box;
    transform-origin: center;
    transition: transform 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
  }
  .icono-bicho.animado:hover, :global(button:hover) .icono-bicho.animado { transform: translateY(-2px); }
  .icono-bicho.animado:hover .nodo, :global(button:hover) .icono-bicho.animado .nodo { transform: scale(1.4); }
  .icono-bicho.animado:hover .girar, :global(button:hover) .icono-bicho.animado .girar { transform: rotate(90deg); }
  .icono-bicho.animado:hover .campana, :global(button:hover) .icono-bicho.animado .campana { transform: rotate(14deg); }
  .icono-bicho.animado:hover .bajar, :global(button:hover) .icono-bicho.animado .bajar { transform: translateY(2px); }
  .icono-bicho.animado:hover .subir, :global(button:hover) .icono-bicho.animado .subir { transform: translateY(-2px); }
  .icono-bicho.animado:hover .avanzar, :global(button:hover) .icono-bicho.animado .avanzar { transform: translateX(3px); }
</style>
