const groups = [
  { name: 'Empresas', match: /^EMPRESAS?_/ },
  { name: 'Gestión de permisos', match: /^(GESTIONAR_IDENTIDAD$|(?:IDENTIDAD|PERMISOS?|ROLES?|USUARIOS?)_)/ },
  { name: 'Navegación', match: /^SIDEBAR[._]/ },
  { name: 'Estudios de mercado', match: /^(?:ESTUDIOS?|INVESTIGACIONES?|INVESTIGACION)_/ },
  { name: 'Productos y servicios', match: /^(CATALOGO|PRODUCTOS?|SERVICIOS?)_/ },
  { name: 'Catálogos del sistema', match: /^CATALOGOS_SISTEMA_/ },
  { name: 'Encuestas', match: /^ENCUESTAS?_/ },
];

const labels: Record<string, string> = {
  'sidebar.estudios': 'Mostrar Estudios de mercado en el menú',
  ESTUDIO_GESTIONAR: 'Publicar, cerrar y consultar estudios de mercado',
  ESTUDIO_RESULTADOS_EMPRESA: 'Consultar estudios y respuestas de las sucursales asignadas',
  ESTUDIO_RESPONDER: 'Contestar estudios abiertos',
  GESTIONAR_IDENTIDAD: 'Administrar usuarios, roles y permisos',
  'sidebar.empresa': 'Mostrar Empresas y sucursales en el menú',
  'sidebar.gestionpermisos': 'Mostrar Gestión de permisos en el menú',
  'sidebar.catalogo': 'Mostrar Productos y servicios en el menú',
  'sidebar.catalogossistema': 'Mostrar Catálogos del sistema en el menú',
  CATALOGOS_SISTEMA_LISTAR: 'Consultar los catálogos del sistema',
  CATALOGOS_SISTEMA_CREAR: 'Crear registros en los catálogos del sistema',
  CATALOGOS_SISTEMA_EDITAR: 'Editar registros de los catálogos del sistema',
  CATALOGOS_SISTEMA_CAMBIAR_ESTATUS: 'Activar o desactivar registros de los catálogos del sistema',
  CATALOGO_GESTIONAR: 'Gestionar el catálogo y las asignaciones de todas las empresas',
  CATALOGO_EMPRESA: 'Consultar el catálogo y gestionar las asignaciones de la empresa vinculada',
  EMPRESA_LISTAR: 'Ver el directorio de empresas',
  EMPRESA_CONSULTAR: 'Consultar fichas de empresa',
  EMPRESA_CREAR: 'Registrar empresas',
  EMPRESA_EDITAR: 'Editar empresas',
  EMPRESA_CAMBIAR_ESTATUS: 'Activar o desactivar empresas',
};

function normalize(value: string) {
  return value.toLowerCase().normalize('NFD').replace(/\p{Diacritic}/gu, '').replace(/[_.-]+/g, ' ');
}

export function groupPermissions(codes: string[], query: string) {
  const terms = normalize(query).trim().split(/\s+/).filter(Boolean);
  const buckets = new Map<string, { code: string; label: string }[]>();
  for (const code of codes) {
    const group = groups.find(({ match }) => match.test(code.toUpperCase()))?.name ?? 'Otros permisos';
    const label = labels[code] ?? code.replace(/[_.]+/g, ' ').toLowerCase().replace(/^./, (letter) => letter.toUpperCase());
    const searchable = normalize(group + ' ' + label + ' ' + code);
    if (!terms.every((term) => searchable.includes(term))) continue;
    const entries = buckets.get(group) ?? [];
    entries.push({ code, label });
    buckets.set(group, entries);
  }
  return [...groups.map(({ name }) => name), 'Otros permisos'].flatMap((name) => {
    const entries = buckets.get(name);
    return entries ? [{ name, entries }] : [];
  });
}
