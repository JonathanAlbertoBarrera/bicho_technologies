<script lang="ts">
  import type { Snippet } from 'svelte';
  import Icono from './Icono.svelte';
  import Estado from './BichoEstado.svelte';

  export interface Columna<T> {
    clave: keyof T;
    titulo: string;
    alineacion?: 'left' | 'right' | 'center';
    ordenable?: boolean;
    filtrable?: boolean;
    render?: Snippet<[T]>;
  }

  interface Props<T extends Record<string, any>> {
    datos: T[];
    columnas: Columna<T>[];
    buscable?: boolean;
    placeholderBusqueda?: string;
    filasPorPagina?: number;
  }

  let {
    datos,
    columnas,
    buscable = true,
    placeholderBusqueda = 'Buscar y presionar Enter...',
    filasPorPagina = 5
  }: Props<any> = $props();

  let textoInput = $state('');
  let busquedaAplicada = $state('');
  let columnaFiltro = $state<string>('todas');
  let columnaOrden = $state<string | null>(null);
  let direccionOrden = $state<'asc' | 'desc'>('asc');
  let paginaActual = $state(1);
  let limitePorPagina = $state(filasPorPagina);

  function ejecutarBusqueda() {
    busquedaAplicada = textoInput.trim();
    paginaActual = 1;
  }

  function limpiarBusqueda() {
    textoInput = '';
    busquedaAplicada = '';
    columnaFiltro = 'todas';
    paginaActual = 1;
  }

  function manejarTecla(e: KeyboardEvent) {
    if (e.key === 'Enter') {
      ejecutarBusqueda();
    }
  }

  function alternarOrden(clave: string, ordenable?: boolean) {
    if (!ordenable) return;
    if (columnaOrden === clave) {
      direccionOrden = direccionOrden === 'asc' ? 'desc' : 'asc';
    } else {
      columnaOrden = clave;
      direccionOrden = 'asc';
    }
  }

  let datosProcesados = $derived.by(() => {
    let resultado = [...datos];

    if (busquedaAplicada) {
      const termino = busquedaAplicada.toLowerCase();
      resultado = resultado.filter((fila) => {
        if (columnaFiltro !== 'todas') {
          return String(fila[columnaFiltro] ?? '').toLowerCase().includes(termino);
        }
        return Object.values(fila).some((val) =>
          String(val).toLowerCase().includes(termino)
        );
      });
    }

    if (columnaOrden) {
      const clave = columnaOrden;
      resultado.sort((a, b) => {
        const valA = a[clave];
        const valB = b[clave];
        if (valA === valB) return 0;
        const comparacion = valA > valB ? 1 : -1;
        return direccionOrden === 'asc' ? comparacion : -comparacion;
      });
    }

    return resultado;
  });

  let totalPaginas = $derived(Math.max(1, Math.ceil(datosProcesados.length / limitePorPagina)));

  let datosPaginados = $derived.by(() => {
    const inicio = (paginaActual - 1) * limitePorPagina;
    return datosProcesados.slice(inicio, inicio + limitePorPagina);
  });
</script>

<div class="tabla-wrapper">
  {#if buscable}
    <div class="tabla-toolbar">
      <div class="controles-filtro">
        <div class="select-grupo">
          <Icono nombre="filtrar" size={16} color="var(--accent-mint)" />
          <select bind:value={columnaFiltro} aria-label="Filtrar por columna">
            <option value="todas">Filtrar por: Todas</option>
            {#each columnas as col}
              <option value={String(col.clave)}>{col.titulo}</option>
            {/each}
          </select>
        </div>

        <div class="buscador">
          <input
            type="text"
            bind:value={textoInput}
            onkeydown={manejarTecla}
            placeholder={placeholderBusqueda}
            aria-label={placeholderBusqueda}
          />
          {#if textoInput}
            <button type="button" class="btn-icon" onclick={limpiarBusqueda} title="Limpiar">
              <Icono nombre="cerrar" size={16} />
            </button>
          {/if}
          <button type="button" class="btn-buscar" onclick={ejecutarBusqueda} title="Buscar">
            <Icono nombre="buscar" size={18} />
          </button>
        </div>
      </div>

      <span class="contador">
        {datosProcesados.length} {datosProcesados.length === 1 ? 'registro' : 'registros'}
      </span>
    </div>
  {/if}

  {#if datosPaginados.length === 0}
    <Estado
      tipo="vacio"
      titulo="Sin coincidencias"
      descripcion="No encontramos registros para '{busquedaAplicada}'."
      textoBoton="Restablecer filtros"
      alHacerClic={limpiarBusqueda}
    />
  {:else}
    <div class="scroll-horizontal">
      <table>
        <thead>
          <tr>
            {#each columnas as col}
              <th
                style="text-align: {col.alineacion ?? 'left'}"
                class:ordenable={col.ordenable}
                onclick={() => alternarOrden(String(col.clave), col.ordenable)}
              >
                {col.titulo}
                {#if col.ordenable}
                  <span class="indicador-orden" class:activo={columnaOrden === String(col.clave)}>
                    {columnaOrden === String(col.clave) && direccionOrden === 'desc' ? '↓' : '↑'}
                  </span>
                {/if}
              </th>
            {/each}
          </tr>
        </thead>
        <tbody>
          {#each datosPaginados as fila}
            <tr>
              {#each columnas as col}
                <td style="text-align: {col.alineacion ?? 'left'}">
                  {#if col.render}
                    {@render col.render(fila)}
                  {:else}
                    {fila[col.clave]}
                  {/if}
                </td>
              {/each}
            </tr>
          {/each}
        </tbody>
      </table>
    </div>

    <footer class="paginador">
      <div class="info-pagina">
        <span>Filas:</span>
        <select
          bind:value={limitePorPagina}
          onchange={() => (paginaActual = 1)}
          aria-label="Filas por página"
        >
          <option value={5}>5</option>
          <option value={10}>10</option>
          <option value={20}>20</option>
        </select>
        <span class="rango">
          Página <strong>{paginaActual}</strong> de <strong>{totalPaginas}</strong>
        </span>
      </div>

      <div class="botones-pagina">
        <button type="button" class="btn-pag" disabled={paginaActual <= 1} onclick={() => paginaActual--}>
          ← Anterior
        </button>
        <button type="button" class="btn-pag" disabled={paginaActual >= totalPaginas} onclick={() => paginaActual++}>
          Siguiente →
        </button>
      </div>
    </footer>
  {/if}
</div>

<style>
  .tabla-wrapper {
    background-color: var(--bg-surface);
    border: 1.5px solid var(--border-subtle);
    border-radius: 16px;
    box-shadow: 4px 4px 0px #071320;
    overflow: hidden;
  }

  .tabla-toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 16px;
    padding: 16px 20px;
    border-bottom: 1px solid rgba(106, 229, 201, 0.2);
    flex-wrap: wrap;
  }

  .controles-filtro {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
    flex: 1;
  }

  .select-grupo {
    display: flex;
    align-items: center;
    gap: 8px;
    background-color: var(--bg-sunken);
    border: 1.5px solid var(--border-subtle);
    border-radius: 12px;
    padding: 6px 12px;
  }

  select {
    background: var(--bg-sunken);
    color: var(--text-main);
    border: none;
    font-size: 17px;
    outline: none;
    cursor: pointer;
  }

  .buscador {
    display: flex;
    align-items: center;
    background-color: var(--bg-sunken);
    border: 1.5px solid var(--border-subtle);
    border-radius: 12px;
    padding-left: 14px;
    overflow: hidden;
    min-width: 260px;
    flex: 1;
    max-width: 380px;
  }

  .buscador:focus-within {
    border-color: var(--accent-cyan);
    box-shadow: 2px 2px 0px var(--brand-blue);
  }

  .buscador input {
    background: none;
    border: none;
    color: var(--text-main);
    font-size: 17px;
    width: 100%;
    padding: 8px 4px;
    outline: none;
  }

  .btn-icon {
    background: none;
    border: none;
    color: var(--text-muted);
    cursor: pointer;
    padding: 6px;
    display: flex;
  }

  .btn-buscar {
    background-color: var(--accent-mint);
    color: var(--bg-main);
    border: none;
    padding: 9px 14px;
    cursor: pointer;
    display: flex;
    align-items: center;
    transition: background-color 0.15s ease;
  }

  .btn-buscar:hover { background-color: var(--accent-cyan); }

  .contador {
    font-size: 16px;
    color: var(--accent-mint);
    background: var(--bg-sunken);
    padding: 4px 12px;
    border-radius: 20px;
    border: 1px solid var(--border-subtle);
  }

  .scroll-horizontal { overflow-x: auto; }
  table { width: 100%; border-collapse: collapse; font-size: 18px; }
  thead { background-color: var(--bg-sunken); }

  th {
    padding: 14px 20px;
    color: var(--accent-mint);
    font-weight: 400;
    border-bottom: 1.5px solid var(--border-subtle);
    white-space: nowrap;
    user-select: none;
  }
  th.ordenable { cursor: pointer; }
  th.ordenable:hover { color: var(--highlight-yellow); }

  .indicador-orden { font-size: 14px; opacity: 0.35; margin-left: 4px; }
  .indicador-orden.activo { opacity: 1; color: var(--highlight-yellow); }

  td {
    padding: 14px 20px;
    color: var(--text-main);
    border-bottom: 1px solid rgba(106, 229, 201, 0.12);
    font-variant-numeric: tabular-nums;
  }

  tbody tr:nth-child(even) { background-color: rgba(9, 23, 38, 0.35); }
  tbody tr:hover { background-color: rgba(76, 224, 229, 0.12); }
  tbody tr:last-child td { border-bottom: none; }

  .paginador {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 16px;
    padding: 14px 20px;
    background-color: var(--bg-sunken);
    border-top: 1px solid var(--border-subtle);
    flex-wrap: wrap;
    font-size: 17px;
  }

  .info-pagina {
    display: flex;
    align-items: center;
    gap: 10px;
    color: var(--text-muted);
  }

  .info-pagina select {
    border: 1px solid var(--border-subtle);
    border-radius: 8px;
    padding: 2px 8px;
  }

  .rango strong { color: var(--accent-mint); font-weight: 400; }
  .botones-pagina { display: flex; gap: 8px; }

  .btn-pag {
    background-color: var(--bg-surface);
    color: var(--text-main);
    border: 1.5px solid var(--border-subtle);
    border-radius: 10px;
    padding: 6px 14px;
    font-size: 17px;
    cursor: pointer;
    transition: border-color 0.15s ease;
  }

  .btn-pag:hover:not(:disabled) {
    border-color: var(--accent-cyan);
    color: var(--accent-cyan);
  }

  .btn-pag:disabled {
    opacity: 0.4;
    cursor: not-allowed;
  }
</style>
