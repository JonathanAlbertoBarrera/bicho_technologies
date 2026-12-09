export type Page<T> = { items: T[]; page: number; totalPages: number };
export type Branch = { id: string; empresaId: string; empresa: string; sucursal: string };
export type Product = { id: string; nombre: string; sucursales: string[] };
export type Format = 'SELECCION_UNICA' | 'SELECCION_MULTIPLE' | 'TEXTO' | 'NUMERO' | 'PRECIO';
export type QuestionType = { id: string; nombre: string; formato: Format };
export type Question = { id: string; productoId: string | null; texto: string; formato: Format; opciones: string[] };
export type Study = { id: string; titulo: string; descripcion: string; activo: boolean; sucursales: Branch[]; totalPreguntas: number };
export type Detail = { ficha: Study; productos: Product[]; preguntas: Question[]; respondido: boolean };
export type Answer = { preguntaId: string; valores: string[] };
export type Results = {
  total: number;
  preguntas: { preguntaId: string; respuestas: number; opciones: Record<string, number>; promedio: number | null }[];
  participaciones: Page<{ fecha: string; respuestas: Answer[] }>;
};

export const isChoice = (format?: Format) => format === 'SELECCION_UNICA' || format === 'SELECCION_MULTIPLE';
