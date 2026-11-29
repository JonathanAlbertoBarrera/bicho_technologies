export const zones = [
  { id: 'novedades', name: 'Novedades', color: 'var(--accent-mint)', stand: [0.6, 1.62] },
  { id: 'bebidas', name: 'Bebidas', color: 'var(--accent-cyan)', stand: [-3.35, -2.17] },
  { id: 'caja', name: 'Caja', color: 'var(--highlight-yellow)', stand: [3.15, 1.7] },
] as const;

export type ZoneId = (typeof zones)[number]['id'];
export type Answers = Record<string, string | string[]>;
export const coffeePrice = 25;
export const colaDiscount = 5;
export const colaPrice = 20;
export const alternativePrice = 22;
export const produce = ['Plátano', 'Manzana', 'Naranja', 'Papaya', 'Fresa', 'Mango', 'Uva', 'Aguacate', 'Tomate', 'Zanahoria', 'Pepino', 'Espinaca'];

interface Question {
  id: string;
  text: string;
  options?: readonly string[];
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
    const reason: Question = { id: 'reason', text: '¿Por qué no sueles comprar Cola Ola?', options: ['Prefiero la cola más accesible', 'Gusto personal', 'No conozco la otra marca', 'Otro motivo'] };
    if (!answers.reason) return [reason];
    const questions = [reason];
    if (answers.reason !== 'Otro motivo') {
      questions.push({ id: 'discount', text: 'Con $5 de descuento ($15 MXN), ¿comprarías Cola Ola?', options: ['Sí, frecuentemente', 'Sí, ocasionalmente', 'No'] });
      if (answers.discount !== 'No') return questions;
    }
    questions.push(
      { id: 'alternative', text: '¿Comprarías otra bebida de cola similar?', options: ['Sí', 'No'] },
      { id: 'alternativePrice', text: '¿Te parecerían bien $22 MXN para esa opción?', options: ['Sí', 'No'] },
    );
    if (answers.alternativePrice === 'No') questions.push({ id: 'price', text: '¿Qué precio te parecería razonable?', kind: 'price' });
    return questions;
  }
  return [{ id: 'wait', text: '¿Cómo te pareció el tiempo de espera?', options: ['Rápido', 'Aceptable', 'Lento'] }];
}
