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
 * Préstamos atrasados, de a páginas: cliente, teléfono, días de atraso y la cuota en mora más vieja (la que se cobra
 * primero), con el total atrasado de toda la cartera.
 * @param {number} [page=0] - Página (desde 0)
 * @param {number} [size=20] - Tamaño (el backend acepta hasta 50)
 * @returns {Promise} Respuesta con `{ totalAtrasado, pagina }` en `data.data` (`pagina` es un Page de Spring)
 */
export const getAtrasadas = (page = 0, size = 20) => api.get('/reportes/atrasadas', { params: { page, size } });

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
