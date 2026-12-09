export function canOpenStudies(permissions: string[]) {
  return permissions.includes('sidebar.estudios') && ['ESTUDIO_GESTIONAR', 'ESTUDIO_RESULTADOS_EMPRESA', 'ESTUDIO_RESPONDER']
    .some((permission) => permissions.includes(permission));
}

export function canOpenSystemCatalogs(permissions: string[]) {
  return permissions.includes('sidebar.catalogossistema') && permissions.includes('CATALOGOS_SISTEMA_LISTAR');
}

export const companyNavigation = 'sidebar.empresa';
export const accessNavigation = 'sidebar.gestionpermisos';

export function canOpenCompanies(permissions: string[]) {
  return permissions.includes(companyNavigation) && [
    'EMPRESA_LISTAR', 'EMPRESA_CONSULTAR', 'EMPRESA_CREAR', 'EMPRESA_EDITAR', 'EMPRESA_CAMBIAR_ESTATUS',
  ].some((permission) => permissions.includes(permission));
}

export function canOpenAccess(permissions: string[]) {
  return permissions.includes(accessNavigation) && permissions.includes('GESTIONAR_IDENTIDAD');
}

export function canOpenCatalog(permissions: string[]) {
  return permissions.includes('sidebar.catalogo') && permissions.some((code) => code === 'CATALOGO_GESTIONAR' || code === 'CATALOGO_EMPRESA');
}
