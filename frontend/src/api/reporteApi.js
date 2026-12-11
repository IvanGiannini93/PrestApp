import api from './axiosConfig';

/**
 * API de reportes del dashboard (admin).
 */

/**
 * Cuotas de préstamos vigentes separadas en pagadas, vencidas y pendientes.
 * @returns {Promise} Respuesta con cantidades y montos por categoría
 */
export const getReporteCobranza = () => api.get('/reportes/cobranza');

/**
 * Próximas cuotas a cobrar.
 * @param {number} [limit=5] - Cantidad máxima (el backend acepta hasta 50)
 * @returns {Promise} Respuesta con las cuotas, por fecha de vencimiento
 */
export const getProximasCuotas = (limit = 5) => api.get('/reportes/proximas-cuotas', { params: { limit } });

/**
 * Cantidad de préstamos por estado.
 * @returns {Promise} Respuesta con un objeto estado → cantidad
 */
export const getContadoresPrestamos = () => api.get('/reportes/contadores-prestamos');

/**
 * Ingresos de los últimos 6 meses (bruto y neto).
 * @returns {Promise} Respuesta con una fila por mes
 */
export const getGananciasMensuales = () => api.get('/reportes/ganancias-mensuales');
