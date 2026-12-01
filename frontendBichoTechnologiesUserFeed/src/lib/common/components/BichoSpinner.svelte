<script>
  let { size = 104, mensaje = '' } = $props();
</script>

<div class="contenedor-spinner" role="status" aria-live="polite">
  <svg
    width={size}
    height={size}
    viewBox="0 0 100 100"
    fill="none"
    xmlns="http://w3.org"
  >
    <!-- Rueda exterior (más lenta para que no maree) -->
    <circle
      cx="50"
      cy="50"
      r="43"
      stroke="var(--brand-blue)"
      stroke-width="4"
      opacity="0.4"
    />

    <circle
      class="rueda-girando"
      cx="50"
      cy="50"
      r="43"
      stroke="var(--accent-cyan)"
      stroke-width="4"
      stroke-linecap="round"
      stroke-dasharray="16 29"
    />

    <!-- EL BICHO DANDO SALTITOS HASTA LA MITAD DERECHA Y CAYENDO -->
    <g class="bicho-saltarin">
      <!-- Patitas traseras -->
      <line x1="43" y1="76" x2="39" y2="85" stroke="var(--accent-cyan)" stroke-width="3.5" stroke-linecap="round" />
      <line x1="56" y1="76" x2="52" y2="85" stroke="var(--accent-cyan)" stroke-width="3.5" stroke-linecap="round" />

      <!-- Alita -->
      <ellipse
        class="alita"
        cx="43"
        cy="56"
        rx="9"
        ry="4.5"
        transform="rotate(-25 43 56)"
        fill="var(--accent-cyan)"
        opacity="0.7"
      />

      <!-- Antenita -->
      <path
        d="M61 53 Q52 44 43 46"
        stroke="var(--accent-mint)"
        stroke-width="3"
        stroke-linecap="round"
      />
      <circle cx="42" cy="46" r="3" fill="var(--highlight-yellow)" />

      <!-- Cuerpo gordito de bicho -->
      <ellipse cx="50" cy="67" rx="14" ry="11" fill="var(--accent-mint)" />
      <!-- Cabecita -->
      <circle cx="62" cy="62" r="9.5" fill="var(--accent-mint)" />

      <!-- Ojo tierno -->
      <circle cx="65.5" cy="60.5" r="2.8" fill="var(--bg-main)" />
      <circle cx="66.5" cy="59.5" r="1.1" fill="var(--text-main)" />

      <!-- Chapita -->
      <ellipse cx="63" cy="65" rx="2.3" ry="1.3" fill="var(--alert-coral)" opacity="0.9" />

      <!-- Patitas delanteras -->
      <line x1="45" y1="76" x2="48" y2="86" stroke="var(--highlight-yellow)" stroke-width="3.5" stroke-linecap="round" />
      <line x1="58" y1="76" x2="61" y2="86" stroke="var(--highlight-yellow)" stroke-width="3.5" stroke-linecap="round" />
    </g>
  </svg>

  {#if mensaje}
    <span class="texto-carga">{mensaje}</span>
  {/if}
</div>

<style>
  .contenedor-spinner {
    display: inline-flex;
    flex-direction: column;
    align-items: center;
    gap: 12px;
  }

  /* Giro tranquilo de la rueda (3.2 segundos por vuelta) */
  .rueda-girando {
    transform-origin: 50px 50px;
    animation: girar-rueda 3.2s linear infinite;
  }

  /* Sube dando 3 saltitos hasta la pared derecha (-82 grados) y se resbala */
  .bicho-saltarin {
    transform-origin: 50px 50px;
    animation: saltar-y-caer 2.4s ease-in-out infinite;
  }

  .alita {
    transform-origin: 48px 58px;
    animation: aleteo 0.25s ease-in-out infinite alternate;
  }

  .texto-carga {
    color: var(--accent-mint);
    font-size: 19px;
    letter-spacing: 0.5px;
  }

  @keyframes girar-rueda {
    100% { transform: rotate(-360deg); }
  }

  @keyframes saltar-y-caer {
    /* Empieza abajo */
    0%   { transform: rotate(0deg) translateY(0px); }
    
    /* Saltito 1 */
    12%  { transform: rotate(-18deg) translateY(-6px); }
    22%  { transform: rotate(-28deg) translateY(0px); }

    /* Saltito 2 */
    34%  { transform: rotate(-45deg) translateY(-6px); }
    44%  { transform: rotate(-55deg) translateY(0px); }

    /* Saltito 3 (llega casi a la mitad de la pared derecha) */
    56%  { transform: rotate(-72deg) translateY(-5px); }
    64%  { transform: rotate(-80deg) translateY(0px); }

    /* Pausa dramática arriba antes de resbalar */
    72%  { transform: rotate(-82deg) translateY(0px); }

    /* ¡Se cae resbalando de regreso al fondo con un rebotito! */
    90%  { transform: rotate(4deg) translateY(0px); }
    100% { transform: rotate(0deg) translateY(0px); }
  }

  @keyframes aleteo {
    0%   { transform: rotate(-20deg) scaleY(1); }
    100% { transform: rotate(-38deg) scaleY(0.75); }
  }
</style>
