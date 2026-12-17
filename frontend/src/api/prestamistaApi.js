import api from './axiosConfig';

/**
 * Datos públicos de un prestamista (nombre visible y estado), para la pantalla de login.
 * @param {string} slug - Slug del prestamista
 * @returns {Promise} Respuesta con `{ slug, nombre, estado }` en `data.data`
 */
export const getPrestamistaPublico = (slug) => api.get(`/prestamistas/${encodeURIComponent(slug)}`);
