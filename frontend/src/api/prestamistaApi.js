import api from './axiosConfig';

/**
 * Marca y estado de un prestamista, sin sesión: para la pantalla de login.
 * @param {string} slug - Slug del prestamista
 * @returns {Promise} Respuesta con `{ slug, nombre, estado, color, logo }` en `data.data` (`logo`: URL o null)
 */
export const getPrestamistaPublico = (slug) => api.get(`/prestamistas/${encodeURIComponent(slug)}`);

/**
 * Marca del prestamista de la sesión (admin o cliente), para el panel y el portal.
 * @returns {Promise} Respuesta con `{ slug, nombre, estado, color, logo }` en `data.data`
 */
export const getMarca = () => api.get('/marca');
