import api from './axiosConfig';

/**
 * Configuración del prestamista del admin: reglas de préstamo, zona horaria, nombre visible y firma de mails.
 * @returns {Promise} Respuesta con la configuración en `data.data`
 */
export const getConfiguracion = () => api.get('/configuracion');

/**
 * Guarda la configuración del prestamista. Rige desde el próximo préstamo.
 * @param {Object} data - Configuración completa (mismos campos que devuelve `getConfiguracion`)
 * @returns {Promise} Respuesta con la configuración guardada
 */
export const actualizarConfiguracion = (data) => api.put('/configuracion', data);
