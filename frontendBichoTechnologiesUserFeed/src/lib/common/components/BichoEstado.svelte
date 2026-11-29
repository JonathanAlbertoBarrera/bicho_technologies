<script lang="ts">
  import Boton from './Boton.svelte';

  interface Props {
    tipo?: '404' | '500' | 'vacio';
    titulo?: string;
    descripcion?: string;
    textoBoton?: string;
    alHacerClic?: () => void;
  }

  let {
    tipo = '404',
    titulo = '',
    descripcion = '',
    textoBoton = '',
    alHacerClic
  }: Props = $props();

  const textosDefecto = {
    '404': {
      titulo: '¡Ups! Nos salimos del mapa (404)',
      descripcion: 'El bicho buscó por todos los rincones, pero esta página no existe o se mudó.',
      boton: 'Volver al inicio'
    },
    '500': {
      titulo: '¡Cortocircuito en las antenas! (500)',
      descripcion: 'Algo falló de nuestro lado. Ya estamos ajustando los cables para arreglarlo.',
      boton: 'Intentar de nuevo'
    },
    'vacio': {
      titulo: 'Todo muy tranquilo por aquí...',
      descripcion: 'Aún no hay nada guardado en este rincón. ¡Anímate a crear el primero!',
      boton: 'Crear nuevo'
    }
  };

  let info = $derived({
    titulo: titulo || textosDefecto[tipo].titulo,
    descripcion: descripcion || textosDefecto[tipo].descripcion,
    boton: textoBoton || textosDefecto[tipo].boton
  });
</script>

<div class="estado-contenedor">
  <div class="ilustracion">
    <svg width="180" height="150" viewBox="0 0 180 150" fill="none" xmlns="http://w3.org">
      <!-- Sombra en el suelo -->
      <ellipse cx="90" cy="134" rx="48" ry="7" fill="var(--brand-blue)" opacity="0.3" />

      {#if tipo === '404'}
        <!-- === ESCENA 404: BICHO CON MAPA AL REVÉS === -->
        <g class="flotando-suave">
          <text x="128" y="42" fill="var(--highlight-yellow)" font-size="28" font-weight="bold" class="interrogacion">?</text>

          <path d="M80 46 Q72 32 64 35" stroke="var(--accent-mint)" stroke-width="3.5" stroke-linecap="round" />
          <circle cx="63" cy="35" r="3.5" fill="var(--highlight-yellow)" />
          <path d="M100 46 Q108 32 116 38" stroke="var(--accent-mint)" stroke-width="3.5" stroke-linecap="round" />
          <circle cx="117" cy="39" r="3.5" fill="var(--highlight-yellow)" />

          <ellipse cx="64" cy="76" rx="11" ry="6" transform="rotate(-20 64 76)" fill="var(--accent-cyan)" opacity="0.5" />
          <ellipse cx="116" cy="76" rx="11" ry="6" transform="rotate(20 116 76)" fill="var(--accent-cyan)" opacity="0.5" />

          <rect x="68" y="45" width="44" height="52" rx="22" fill="var(--accent-mint)" />

          <circle cx="81" cy="64" r="5" fill="var(--bg-main)" />
          <circle cx="99" cy="64" r="5" fill="var(--bg-main)" />
          <circle cx="83" cy="62" r="2" fill="var(--text-main)" />
          <circle cx="101" cy="62" r="2" fill="var(--text-main)" />

          <path d="M86 74 Q90 72 94 75" stroke="var(--bg-main)" stroke-width="2.5" stroke-linecap="round" />

          <g transform="translate(55, 82) rotate(-4)">
            <polygon points="0,8 23,0 47,8 70,0 70,34 47,42 23,34 0,42" fill="var(--highlight-yellow)" stroke="var(--bg-main)" stroke-width="2.5" stroke-linejoin="round" />
            <path d="M12 24 Q28 12 42 24 T58 16" stroke="var(--brand-blue)" stroke-width="2.5" stroke-dasharray="4 4" stroke-linecap="round" />
            <path d="M54 12 L62 20 M62 12 L54 20" stroke="var(--alert-coral)" stroke-width="3" stroke-linecap="round" />
          </g>
        </g>

      {:else if tipo === '500'}
        <!-- === ESCENA 500: CORTOCIRCUITO Y ANTENA CHUECA === -->
        <g class="temblor-suave">
          <path class="chispa-error" d="M122 34 L132 24 M126 42 L138 40 M116 26 L120 15" stroke="var(--alert-coral)" stroke-width="3" stroke-linecap="round" />

          <path d="M80 50 Q70 36 62 39" stroke="var(--accent-mint)" stroke-width="3.5" stroke-linecap="round" />
          <circle cx="61" cy="39" r="3.5" fill="var(--highlight-yellow)" />

          <path d="M100 50 L110 38 L118 48" stroke="var(--alert-coral)" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round" />
          <circle cx="119" cy="50" r="3.5" fill="var(--alert-coral)" />

          <rect x="68" y="49" width="44" height="54" rx="22" fill="var(--accent-mint)" />

          <path d="M77 65 L85 73 M85 65 L77 73" stroke="var(--bg-main)" stroke-width="3" stroke-linecap="round" />
          <path d="M95 65 L103 73 M103 65 L95 73" stroke="var(--bg-main)" stroke-width="3" stroke-linecap="round" />

          <ellipse cx="75" cy="78" rx="3.5" ry="2" fill="var(--alert-coral)" />
          <ellipse cx="105" cy="78" rx="3.5" ry="2" fill="var(--alert-coral)" />

          <path d="M83 84 Q86.5 80 90 84 Q93.5 88 97 84" stroke="var(--bg-main)" stroke-width="2.5" stroke-linecap="round" />

          <line x1="80" y1="103" x2="76" y2="122" stroke="var(--highlight-yellow)" stroke-width="4" stroke-linecap="round" />
          <line x1="100" y1="103" x2="104" y2="122" stroke="var(--highlight-yellow)" stroke-width="4" stroke-linecap="round" />
        </g>

      {:else}
        <!-- === ESCENA VACÍO: BICHO CON LUPA GIGANTE === -->
        <g class="buscando">
          <path d="M76 52 Q68 38 60 40" stroke="var(--accent-mint)" stroke-width="3.5" stroke-linecap="round" />
          <circle cx="59" cy="40" r="3.5" fill="var(--highlight-yellow)" />
          <path d="M94 52 Q100 38 108 40" stroke="var(--accent-mint)" stroke-width="3.5" stroke-linecap="round" />
          <circle cx="109" cy="40" r="3.5" fill="var(--highlight-yellow)" />

          <rect x="64" y="50" width="42" height="50" rx="21" fill="var(--accent-mint)" />

          <circle cx="78" cy="68" r="4.5" fill="var(--bg-main)" />
          <circle cx="94" cy="68" r="4.5" fill="var(--bg-main)" />
          <circle cx="80" cy="67" r="1.8" fill="var(--text-main)" />
          <circle cx="96" cy="67" r="1.8" fill="var(--text-main)" />

          <path d="M82 78 Q86 82 90 78" stroke="var(--bg-main)" stroke-width="2.5" stroke-linecap="round" />

          <line x1="76" y1="100" x2="74" y2="120" stroke="var(--highlight-yellow)" stroke-width="4" stroke-linecap="round" />
          <line x1="94" y1="100" x2="96" y2="120" stroke="var(--highlight-yellow)" stroke-width="4" stroke-linecap="round" />

          <g transform="translate(102, 72)">
            <line x1="0" y1="18" x2="14" y2="32" stroke="var(--highlight-yellow)" stroke-width="5" stroke-linecap="round" />
            <circle cx="24" cy="10" r="16" fill="var(--bg-main)" stroke="var(--accent-cyan)" stroke-width="4" />
            <path d="M17 4 A 10 10 0 0 1 28 2" stroke="var(--text-main)" stroke-width="2.5" stroke-linecap="round" opacity="0.7" />
          </g>
        </g>
      {/if}
    </svg>
  </div>

  <h2>{info.titulo}</h2>
  <p>{info.descripcion}</p>

  {#if alHacerClic}
    <Boton
      variante={tipo === '500' ? 'alerta' : 'primario'}
      onclick={alHacerClic}
    >
      {info.boton}
    </Boton>
  {/if}
</div>

<style>
  .estado-contenedor {
    display: flex;
    flex-direction: column;
    align-items: center;
    text-align: center;
    padding: 32px 20px;
    max-width: 440px;
    margin: 0 auto;
  }

  .ilustracion {
    margin-bottom: 12px;
  }

  h2 {
    color: var(--accent-mint);
    font-size: 28px;
    margin: 0 0 8px;
  }

  p {
    color: var(--text-muted);
    font-size: 19px;
    margin: 0 0 24px;
    line-height: 1.45;
  }

  .flotando-suave {
    animation: flotar 2.8s ease-in-out infinite;
  }

  .interrogacion {
    transform-origin: 135px 35px;
    animation: balanceo-signo 2s ease-in-out infinite;
  }

  .chispa-error {
    animation: parpadeo-chispa 0.8s ease-in-out infinite alternate;
  }

  .buscando {
    transform-origin: 90px 100px;
    animation: inclinar-lupa 2.5s ease-in-out infinite;
  }

  @keyframes flotar {
    0%, 100% { transform: translateY(0px); }
    50% { transform: translateY(-6px); }
  }

  @keyframes balanceo-signo {
    0%, 100% { transform: rotate(-10deg); }
    50% { transform: rotate(12deg); }
  }

  @keyframes parpadeo-chispa {
    0% { opacity: 0.3; transform: scale(0.9); }
    100% { opacity: 1; transform: scale(1.1); }
  }

  @keyframes inclinar-lupa {
    0%, 100% { transform: rotate(0deg); }
    50% { transform: rotate(5deg); }
  }
</style>
