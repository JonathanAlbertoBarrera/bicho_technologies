<script lang="ts">
  import logoBicho from './assets/logoBicho_Tec.webp';
  import mascotaBicho from './assets/bichoTecMascota.webp';
  import Spinner from './lib/common/components/BichoSpinner.svelte';
  import Estado from './lib/common/components/BichoEstado.svelte';
  import Boton from './lib/common/components/Boton.svelte';
  import Tarjeta from './lib/common/components/Tarjeta.svelte';
  import Input from './lib/common/components/Input.svelte';
  import Modal from './lib/common/components/Modal.svelte';
  import Toast from './lib/common/components/Toast.svelte';
  import Icono, { type NombreIcono } from './lib/common/components/Icono.svelte';
  import Tabla, { type Columna } from './lib/common/components/Tabla.svelte';

  let nombreSucursal = $state('');
  let errorInput = $state('');
  let modalAbierto = $state(false);
  let toastVisible = $state(false);
  let toastMensaje = $state('');
  let toastTipo = $state<'exito' | 'error' | 'info'>('info');

  const listaIconos: NombreIcono[] = [
    'inicio', 'menu', 'cerrar', 'buscar', 'filtrar', 'config', 'usuario', 'notificacion',
    'agregar', 'editar', 'eliminar', 'guardar', 'descargar', 'subir', 'sincronizar',
    'datos', 'retail', 'tendencia', 'almacen', 'calendario',
    'check', 'alerta', 'info', 'flechaDerecha'
  ];

  interface SucursalRetail {
    codigo: string;
    tienda: string;
    ventasMes: string;
    rotacion: string;
    estado: 'Óptimo' | 'Stock Bajo' | 'Sincronizando';
  }

  const sucursales: SucursalRetail[] = [
    { codigo: 'MOR-01', tienda: 'Cuernavaca Centro', ventasMes: '$482,500', rotacion: '94.2%', estado: 'Óptimo' },
    { codigo: 'MOR-02', tienda: 'Temixco Plaza', ventasMes: '$319,800', rotacion: '78.5%', estado: 'Stock Bajo' },
    { codigo: 'CDMX-09', tienda: 'Polanco Flagship', ventasMes: '$915,200', rotacion: '97.8%', estado: 'Óptimo' },
    { codigo: 'PUE-04', tienda: 'Angelópolis', ventasMes: '$610,000', rotacion: '89.1%', estado: 'Sincronizando' }
  ];

  const columnas: Columna<SucursalRetail>[] = [
    { clave: 'codigo', titulo: 'ID', ordenable: true },
    { clave: 'tienda', titulo: 'Sucursal', ordenable: true },
    { clave: 'ventasMes', titulo: 'Ventas (MXN)', alineacion: 'right', ordenable: true },
    { clave: 'rotacion', titulo: 'Rotación Inv.', alineacion: 'right', ordenable: true },
    { clave: 'estado', titulo: 'Estatus ETL', alineacion: 'center', render: celdaEstado }
  ];

  function guardar() {
    toastMensaje = 'Cambios guardados correctamente';
    toastTipo = 'exito';
    toastVisible = true;
  }

  function probarValidacion() {
    if (!nombreSucursal.trim()) {
      errorInput = 'Ingresa un código de tienda válido (ej. SUC-042).';
      toastMensaje = 'Faltan datos obligatorios.';
      toastTipo = 'error';
      toastVisible = true;
      return;
    }

    errorInput = '';
    toastMensaje = `Sucursal ${nombreSucursal} conectada`;
    toastTipo = 'exito';
    toastVisible = true;
  }
</script>

{#snippet celdaEstado(fila: SucursalRetail)}
  <span
    style="
      display: inline-flex; align-items: center; gap: 6px; padding: 3px 12px; border-radius: 20px; font-size: 16px;
      background: {fila.estado === 'Óptimo' ? 'rgba(106, 229, 201, 0.15)' : fila.estado === 'Stock Bajo' ? 'rgba(255, 136, 130, 0.15)' : 'rgba(252, 228, 150, 0.15)'};
      color: {fila.estado === 'Óptimo' ? 'var(--accent-mint)' : fila.estado === 'Stock Bajo' ? 'var(--alert-coral)' : 'var(--highlight-yellow)'};
      border: 1px solid currentColor;
    "
  >
    <Icono nombre={fila.estado === 'Óptimo' ? 'check' : fila.estado === 'Stock Bajo' ? 'alerta' : 'sincronizar'} size={14} />
    {fila.estado}
  </span>
{/snippet}

<main class="contenedor-muestrario">
  <!-- 1. IDENTIDAD Y SPINNER -->
  <Tarjeta titulo="1. Identidad Visual y Carga" subtitulo="Logotipo, mascota oficial y spinner animado en SVG">
    <div class="fila-centrada">
      <img src={logoBicho} alt="Bicho Technologies" width="260" />
      <img src={mascotaBicho} alt="Mascota Bicho Technologies" width="200" />
      <Spinner size={140} mensaje="Cargando... Bicho está trabajando" />
    </div>
  </Tarjeta>

  <!-- 2. BOTONES Y ACCIONES -->
  <Tarjeta titulo="2. Botones Interactivos" subtitulo="Variantes táctiles con micro-animación en iconos">
    <div class="fila-botones">
      <Boton onclick={guardar}>
        <Icono nombre="guardar" size={20} />
        Guardar cambios
      </Boton>
      <Boton variante="secundario">
        <Icono nombre="buscar" size={20} />
        Ver detalles
      </Boton>
      <Boton variante="destacado">¡Oferta especial!</Boton>
      <Boton variante="alerta" onclick={() => (modalAbierto = true)}>
        <Icono nombre="eliminar" size={20} />
        Eliminar cuenta
      </Boton>
    </div>
  </Tarjeta>

  <!-- 3. ESTADOS DEL SISTEMA EN UNA MISMA FILA -->
  <Tarjeta titulo="3. Pantallas de Estado" subtitulo="Ilustraciones SVG ligeras para errores y vistas sin datos">
    <div class="grid-estados">
      <div class="caja-estado">
        <Estado tipo="404" alHacerClic={() => alert('Clic en 404')} />
      </div>
      <div class="caja-estado">
        <Estado tipo="500" alHacerClic={() => alert('Clic en 500')} />
      </div>
      <div class="caja-estado">
        <Estado tipo="vacio" alHacerClic={() => alert('Clic en vacío')} />
      </div>
    </div>
  </Tarjeta>

  <!-- 4. FORMULARIO E INPUTS -->
  <Tarjeta
    titulo="4. Configuración de Punto de Venta (Retail)"
    subtitulo="Conecta el flujo de inventario y ventas diarias al motor analítico."
    destacada={true}
  >
    <div class="columna-form">
      <Input
        label="Identificador de Sucursal"
        name="sucursal"
        placeholder="Ej. MX-MOR-001"
        ayuda="Código interno asignado en el ERP corporativo."
        error={errorInput}
        required={true}
        bind:value={nombreSucursal}
      />
      <div>
        <Boton onclick={probarValidacion}>
          <Icono nombre="sincronizar" size={20} />
          Validar sucursal
        </Boton>
      </div>
    </div>
  </Tarjeta>

  <!-- 5. TABLA DE DATOS RETAIL -->
  <section>
    <h2 style="margin-bottom: 12px;">5. Tabla Analítica de Sucursales</h2>
    <Tabla
      datos={sucursales}
      {columnas}
      placeholderBusqueda="Buscar sucursal, código o estatus..."
    />
  </section>

  <!-- 6. CATÁLOGO DE ICONOGRAFÍA -->
  <Tarjeta
    titulo="6. Catálogo de Iconografía del Sistema"
    subtitulo="Trazos vectoriales personalizados duotono (pasa el cursor encima)"
  >
    <div class="grid-iconos">
      {#each listaIconos as item}
        <div class="item-icono">
          <Icono nombre={item} size={28} color="var(--accent-mint)" />
          <span>{item}</span>
        </div>
      {/each}
    </div>
  </Tarjeta>
</main>

<Modal
  bind:abierto={modalAbierto}
  titulo="Confirmar eliminación"
  alCerrar={() => (modalAbierto = false)}
>
  <p>Esta acción eliminará la cuenta y los históricos de retail asociados. ¿Deseas continuar?</p>

  {#snippet acciones()}
    <Boton variante="secundario" onclick={() => (modalAbierto = false)}>Cancelar</Boton>
    <Boton
      variante="alerta"
      onclick={() => {
        modalAbierto = false;
        toastMensaje = 'Cuenta eliminada';
        toastTipo = 'error';
        toastVisible = true;
      }}
    >
      Sí, eliminar
    </Boton>
  {/snippet}
</Modal>

<Toast bind:visible={toastVisible} mensaje={toastMensaje} tipo={toastTipo} />

<style>
  .contenedor-muestrario {
    max-width: 1240px;
    margin: 0 auto;
    padding: 40px 24px;
    display: flex;
    flex-direction: column;
    gap: 32px;
  }

  .fila-centrada {
    display: flex;
    align-items: center;
    justify-content: space-around;
    flex-wrap: wrap;
    gap: 24px;
  }

  .fila-botones {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 16px;
  }

  /* Pone los 3 estados en una sola fila en pantallas medianas/grandes */
  .grid-estados {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 20px;
  }

  @media (max-width: 960px) {
    .grid-estados {
      grid-template-columns: 1fr;
    }
  }

  .caja-estado {
    border: 1px solid rgba(106, 229, 201, 0.15);
    border-radius: 14px;
    background: rgba(15, 38, 62, 0.45);
    display: flex;
    align-items: center;
  }

  .columna-form {
    display: flex;
    flex-direction: column;
    gap: 16px;
    max-width: 480px;
  }

  .grid-iconos {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(110px, 1fr));
    gap: 16px;
    text-align: center;
  }

  .item-icono {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
    padding: 12px;
    border: 1px solid var(--border-subtle);
    border-radius: 12px;
    background: rgba(15, 38, 62, 0.5);
  }

  .item-icono span {
    font-size: 15px;
    color: var(--text-muted);
  }
</style>
