export const zones = [
  { id: 'novedades', name: 'Nuevos productos y servicios', color: 'var(--accent-mint)', stand: [0.6, 1.62] },
  { id: 'bebidas', name: 'Aumento de ventas', color: 'var(--accent-cyan)', stand: [-3.35, -2.17] },
  { id: 'caja', name: 'Evaluación de servicio', color: 'var(--highlight-yellow)', stand: [2.88, 3.64] },
] as const;

export type ZoneId = (typeof zones)[number]['id'];
export type Answers = Record<string, string | string[]>;
export const coffeePrice = 25;
export const colaDiscount = 5;
export const colaPrice = 20;
export const alternativePrice = 22;
export const colas = [
  { id: 1, name: 'Cola #1 · Faro' },
  { id: 2, name: 'Cola #2 · Ola' },
  { id: 3, name: 'Cola #3 · Brava' },
] as const;
export type ColaId = (typeof colas)[number]['id'];
export const produce = ['Plátano', 'Manzana', 'Naranja', 'Papaya', 'Fresa', 'Mango', 'Uva', 'Aguacate', 'Tomate', 'Zanahoria', 'Pepino', 'Espinaca'];

interface Question {
  id: string;
  text: string;
  options?: readonly string[];
  colas?: readonly ColaId[];
  kind?: 'services' | 'number' | 'price' | 'produce';
}

export function surveyFor(zone: ZoneId, answers: Answers): Question[] {
  if (zone === 'novedades') {
    const service: Question = { id: 'service', text: '¿Qué NUEVO servicio preferirías?', options: ['Fruta y verdura', 'Café de máquina'], kind: 'services' };
    if (!answers.service) return [service];
    if (answers.service === 'Café de máquina') {
      return [
        service,
        { id: 'frequency', text: '¿Cuántas veces por semana comprarías café?', kind: 'number' },
        { id: 'acceptPrice', text: '¿Comprarías un café por $25 MXN?', options: ['Sí', 'No'] },
        ...(answers.acceptPrice === 'No' ? [{ id: 'price', text: '¿A qué precio sí comprarías el café?', kind: 'price' } as const] : []),
      ];
    }
    return [
      service,
      { id: 'frequency', text: '¿Cuántos días a la semana comprarías fruta o verdura?', kind: 'number' },
      { id: 'produce', text: 'Elige los 5 productos que comprarías con mayor frecuencia', options: produce, kind: 'produce' },
    ];
  }
  if (zone === 'bebidas') {
    const reason: Question = { id: 'reason', text: '¿Por qué no sueles comprar la Cola #2 · Ola?', options: ['Prefiero la cola más accesible', 'Gusto personal', 'No conozco la otra marca', 'Otro motivo'], colas: [1, 2] };
    if (!answers.reason) return [reason];
    const questions = [reason];
    if (answers.reason !== 'Otro motivo') {
      questions.push({ id: 'discount', text: '¿Comprarías la Cola #2 · Ola con $5 de descuento ($15 MXN)?', options: ['Sí, frecuentemente', 'Sí, ocasionalmente', 'No'], colas: [2] });
      if (answers.discount !== 'No') return questions;
    }
    questions.push(
      { id: 'alternative', text: '¿Comprarías la Cola #3 · Brava?', options: ['Sí', 'No'], colas: [3] },
      { id: 'alternativePrice', text: '¿Te parecerían bien $22 MXN por la Cola #3 · Brava?', options: ['Sí', 'No'], colas: [3] },
    );
    if (answers.alternativePrice === 'No') questions.push({ id: 'price', text: '¿Qué precio pagarías por la Cola #3 · Brava?', kind: 'price', colas: [3] });
    return questions;
  }
  return [{ id: 'wait', text: '¿Cómo calificarías la atención que recibiste en caja?', options: ['Muy bueno', 'Bueno', 'Por mejorar'] }];
}
