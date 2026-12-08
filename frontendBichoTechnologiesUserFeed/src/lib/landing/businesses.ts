import { zones, type ZoneId } from './retail-demo';

export type BusinessId = 'tienda' | 'restaurante' | 'hotel' | 'gimnasio' | 'eventos';

export interface Station {
  id: ZoneId;
  name: string;
  color: string;
  stand: readonly [number, number];
  question?: { id: string; text: string; options: readonly string[] };
}

interface Business {
  id: BusinessId;
  label: string;
  scene: string;
  context: string;
  stations: readonly Station[];
  checklist: readonly string[];
}

const stations = (items: readonly [string, string, readonly string[]][]): Station[] => items.map(([name, text, options], index) => ({
  id: zones[index].id,
  name,
  color: zones[index].color,
  stand: index === 0 ? [0, 1.25] : index === 1 ? [-3.1, -1.52] : [3.1, 2.52],
  question: { id: 'response', text, options },
}));

export const businesses: readonly Business[] = [
  {
    id: 'tienda', label: 'Tiendas', context: 'una tienda', scene: 'Explora la tienda', stations: zones,
    checklist: [
      'Elegir productos o servicios para lanzar',
      'Estimar stock inicial y frecuencia de compra',
      'Entender por qué un producto vende poco',
      'Comparar precios, descuentos y promociones',
      'Evaluar la atención en caja',
      'Encontrar diferencias entre sucursales',
    ],
  },
  {
    id: 'restaurante', label: 'Restaurantes', context: 'un restaurante', scene: 'Explora el restaurante',
    stations: stations([
      ['Nuevos platillos', '¿Qué sumarías al menú?', ['Tacos de setas', 'Pulpo a la parrilla', 'Bowl de temporada']],
      ['Platillos poco pedidos', '¿Qué te animaría a probar un platillo que nunca pides?', ['Una degustación', 'Una mejor descripción', 'Un precio de prueba']],
      ['Música en vivo', '¿Qué música prefieres mientras cenas?', ['Jazz acústico', 'Trío de boleros', 'Sin música en vivo']],
    ]),
    checklist: [
      'Elegir nuevos platillos y tamaños de porción',
      'Detectar por qué se piden poco ciertos platillos',
      'Probar precios y promociones del menú',
      'Elegir grupos musicales y horarios',
      'Medir la atención y los tiempos de servicio',
      'Descubrir qué motiva una segunda visita',
    ],
  },
  {
    id: 'hotel', label: 'Hoteles', context: 'un hotel', scene: 'Explora el hotel',
    stations: stations([
      ['Servicios de estancia', '¿Qué servicio usarías durante tu estancia?', ['Alberca climatizada', 'Gimnasio abierto 24 h', 'Transporte al aeropuerto']],
      ['Confort de habitación', '¿Qué priorizarías en tu habitación?', ['Mayor silencio', 'Mejor colchón', 'Espacio para trabajar']],
      ['Atención en recepción', '¿Qué mejoraría tu llegada al hotel?', ['Registro más rápido', 'Información más clara', 'Entrega de equipaje']],
    ]),
    checklist: [
      'Detectar fallas en recepción, limpieza o salida',
      'Priorizar gimnasio, alberca, spa o transporte',
      'Entender qué buscan huéspedes de negocios y familias',
      'Mejorar el descanso y el confort de la habitación',
      'Elegir opciones para el desayuno o servicio a la habitación',
      'Identificar qué hace que un huésped regrese',
    ],
  },
  {
    id: 'gimnasio', label: 'Gimnasios', context: 'un gimnasio', scene: 'Explora el gimnasio',
    stations: stations([
      ['Equipo prioritario', '¿Qué equipo agregarías primero?', ['Rack de fuerza', 'Bicicletas estáticas', 'Más caminadoras']],
      ['Clases y horarios', '¿Qué clase tomarías con regularidad?', ['Movilidad por la mañana', 'Fuerza por la tarde', 'Entrenamiento funcional de noche']],
      ['Renovación de membresía', '¿Qué pesaría más al renovar?', ['Horarios más amplios', 'Mejor acompañamiento', 'Un plan más accesible']],
    ]),
    checklist: [
      'Priorizar equipos para comprar o renovar',
      'Elegir clases y horarios con mayor demanda',
      'Detectar saturación en horas pico',
      'Entender por qué se cancela una membresía',
      'Probar beneficios y planes de precio',
      'Evaluar la asesoría de instructores',
    ],
  },
  {
    id: 'eventos', label: 'Salones de eventos', context: 'un salón de eventos', scene: 'Explora el salón de eventos',
    stations: stations([
      ['Paquetes de banquete', '¿Qué incluirías en tu paquete?', ['Menú de tres tiempos', 'Estaciones de comida', 'Brunch con bebidas']],
      ['Entretenimiento', '¿Qué preferirías para tu evento?', ['DJ con iluminación', 'Grupo en vivo', 'Música acústica']],
      ['Experiencia del invitado', '¿Qué mejorarías primero para tus invitados?', ['Recepción y guardarropa', 'Servicio de bebidas', 'Acceso y estacionamiento']],
    ]),
    checklist: [
      'Diseñar paquetes de banquete según el tipo de evento',
      'Comparar menús, barra y opciones para dietas especiales',
      'Elegir entretenimiento e iluminación',
      'Encontrar fallas en accesos, recepción y servicio',
      'Evaluar precios y extras antes de incorporarlos',
      'Identificar qué impulsa recomendaciones y nuevas reservas',
    ],
  },
];
