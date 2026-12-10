import api from './axiosConfig';

/**
 * API de gestión de cuotas.
 */

/**
 * Obtiene las cuotas pendientes del cliente logueado.
 * @returns {Promise} Lista de cuotas pendientes
 */
export const getMisCuotas = () => api.get('/mis-cuotas');

/**
 * Obtiene el préstamo activo del cliente logueado.
 * @returns {Promise} Préstamo activo
 */
export const getMiPrestamo = () => api.get('/mi-prestamo');

/**
 * Obtiene el historial de préstamos del cliente logueado.
 * @returns {Promise} Lista de préstamos completados
 */
export const getMiHistorial = () => api.get('/mi-historial');
