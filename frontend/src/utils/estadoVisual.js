import { Ban, CalendarClock, CircleCheck, CircleDot, Clock, Send, TriangleAlert, UserX } from 'lucide-react';
import { cantidad, diasHasta } from './formatters';

/**
 * Estado del backend → texto, color de estado (ver `theme/clasesDeEstado.js`) e ícono. Es el único lugar que lo
 * decide: badges, tarjetas de cuota y listas lo usan para que cada estado se vea igual en todas las pantallas.
 */
const ESTADOS = {
  PAGADA: { texto: 'Pagada', color: 'exito', icono: CircleCheck },
  COMPLETADO: { texto: 'Completado', color: 'exito', icono: CircleCheck },
  PENDIENTE: { texto: 'Pendiente', color: 'neutro', icono: CalendarClock },
  EN_MORA: { texto: 'Atrasado', color: 'error', icono: TriangleAlert },
  ACTIVO: { texto: 'Activo', color: 'info', icono: CircleDot },
  CANCELADO: { texto: 'Cancelado', color: 'neutro', icono: Ban },
  CANCELADA: { texto: 'Cancelada', color: 'neutro', icono: Ban },
  VIGENTE: { texto: 'Vigente', color: 'exito', icono: CircleCheck },
  ANULADO: { texto: 'Anulado', color: 'neutro', icono: Ban },
  SUSPENDIDO: { texto: 'Suspendido', color: 'neutro', icono: Ban },
  // Acceso de un cliente al portal
  SIN_INVITAR: { texto: 'Sin invitar', color: 'neutro', icono: UserX },
  INVITADO: { texto: 'Invitado', color: 'aviso', icono: Send },
  YA_ENTRO: { texto: 'Ya entró', color: 'exito', icono: CircleCheck },
};

/** Estados que tienen texto propio (para la página /ui). */
export const ESTADOS_CONOCIDOS = Object.keys(ESTADOS);

const VENCE_HOY = { texto: 'Vence hoy', color: 'aviso', icono: Clock };

/**
 * Cómo se muestra un estado. Con la fecha de vencimiento (cuotas), una pendiente que vence hoy pasa a «Vence hoy»
 * y una en mora dice cuántos días de atraso lleva. La mora la decide el backend: acá no se recalcula.
 * @param {string} estado - Estado del backend (PAGADA, PENDIENTE, EN_MORA, ACTIVO...)
 * @param {string} [fechaVencimiento] - `yyyy-MM-dd`, solo para cuotas
 * @returns {{ texto: string, color: string, icono: import('lucide-react').LucideIcon }} Estado visual
 */
export function estadoVisual(estado, fechaVencimiento) {
  const base = ESTADOS[estado] || { texto: estado, color: 'neutro', icono: CircleDot };
  if (!fechaVencimiento) return base;

  const dias = diasHasta(fechaVencimiento);
  if (estado === 'EN_MORA') {
    const atraso = Math.max(-dias, 1);
    return { ...base, texto: `Atrasada · ${cantidad(atraso, 'día')}` };
  }
  if (estado === 'PENDIENTE' && dias === 0) return VENCE_HOY;
  return base;
}
