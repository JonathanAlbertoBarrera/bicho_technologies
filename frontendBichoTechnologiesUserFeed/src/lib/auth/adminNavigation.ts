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
