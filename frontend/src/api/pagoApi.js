import api from './axiosConfig';

/**
 * API de pagos de cuotas (admin).
 */

/** Medios de pago que se pueden elegir al pagar. */
export const MEDIOS_PAGO = [
  { value: 'EFECTIVO', label: 'Efectivo' },
  { value: 'TRANSFERENCIA', label: 'Transferencia' },
  { value: 'OTRO', label: 'Otro' },
];

/** Medios que pone el sistema y no se eligen al pagar. */
const MEDIOS_DEL_SISTEMA = { NO_REGISTRADO: 'Sin registrar', CARGA_INICIAL: 'Carga inicial' };

/**
 * Nombre legible de un medio de pago.
 * @param {string} medio - Valor del backend
 * @returns {string} Etiqueta
 */
export const etiquetaMedioPago = (medio) =>
  MEDIOS_PAGO.find((m) => m.value === medio)?.label || MEDIOS_DEL_SISTEMA[medio] || medio;

/** Hasta cuántos días atrás se puede registrar un cobro (como `PagoUseCase.DIAS_HACIA_ATRAS` del backend). */
export const DIAS_HACIA_ATRAS = 30;

/**
 * Registra un pago de una cuota: por defecto lo que falta, con fecha de hoy.
 * @param {number} cuotaId - ID de la cuota
 * @param {string} medioPago - EFECTIVO, TRANSFERENCIA u OTRO
 * @param {{ monto?: number, fecha?: string }} [opciones] - Pago parcial (nunca más de lo que falta) y fecha real
 *   (`yyyy-MM-dd`, hasta `DIAS_HACIA_ATRAS` días atrás)
 * @returns {Promise} Pago registrado
 */
export const registrarPago = (cuotaId, medioPago, opciones = {}) =>
  api.post(`/cuotas/${cuotaId}/pagos`, { medioPago, monto: opciones.monto, fecha: opciones.fecha });

/**
 * Anula un pago: la cuota vuelve a pendiente (o en mora) y el monto vuelve al saldo.
 * @param {number} pagoId - ID del pago
 * @param {string} motivo - Motivo de la anulación
 * @returns {Promise} Pago anulado
 */
export const anularPago = (pagoId, motivo) => api.post(`/pagos/${pagoId}/anular`, { motivo });

/**
 * Lista los pagos (vigentes y anulados) de un préstamo.
 * @param {number} prestamoId - ID del préstamo
 * @returns {Promise} Lista de pagos
 */
export const getPagosPrestamo = (prestamoId) => api.get(`/prestamos/${prestamoId}/pagos`);
