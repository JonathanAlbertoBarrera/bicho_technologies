export type Tipo = 'PRODUCTO' | 'SERVICIO';
export interface Empresa { id: string; nombre: string; activa: boolean }
export interface Sucursal { id: string; empresaId: string; nombre: string; pais: string; estado: string; direccion?: string; activa: boolean; tipoEstablecimiento?: string | null }
export interface Alcance { general: boolean; empresa: Empresa | null; sucursal: Sucursal | null; contexto: string | null; contextos: ContextoCatalogo[] }
export interface Cobertura { sucursalId: string; nombre: string; activa: boolean; precio: number; precioPropio: boolean; etiquetas: string[]; etiquetasPropias: boolean }
export interface Articulo {
  id: string; nombre: string; tipo: Tipo; descripcion: string; precio: number;
  activo: boolean; creado: string; imagen: boolean; etiquetas: string[]; empresas?: string[]; totalEmpresas?: number;
}
export interface Asignacion {
  id: string; empresaId: string; empresa: string; precio: number; activa: boolean; etiquetas: string[]; sucursales: Cobertura[];
}
export interface Pagina<T> { items: T[]; page: number; totalPages: number }
export interface Precio { precio: number; registrado: string }

export const moneda = new Intl.NumberFormat('es-MX', { style: 'currency', currency: 'MXN' });
export const fecha = new Intl.DateTimeFormat('es-MX', { dateStyle: 'medium', timeStyle: 'medium' });

export function etiquetas(texto: string) {
  return [...new Set(texto.split(',').map((tag) => tag.trim()).filter(Boolean))];
}
export interface BranchDraft {
  sucursalId: string; nombre: string; available: boolean; activa: boolean;
  precio?: number; tags?: string; recorded: boolean;
}
export function coberturaPayload(rows: BranchDraft[]) {
  return rows.filter((row) => row.available && (row.activa || row.recorded)).map((row) => ({
    sucursalId: row.sucursalId, activa: row.activa, precio: row.precio ?? null,
    etiquetas: row.tags === undefined ? null : etiquetas(row.tags),
  }));
}
export interface VinculoEmpresa { empresaId: string; empresa: string; sucursalId: string | null }
export interface ContextoCatalogo { id: string; empresa: Empresa; sucursal: Sucursal | null }
