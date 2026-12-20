import api from './axiosConfig';

/**
 * API del panel de la plataforma (solo SUPERADMIN): prestamistas con sus métricas.
 */

/**
 * Lista los prestamistas con sus métricas (clientes, préstamos activos, último acceso).
 * @returns {Promise} Respuesta con la lista en `data.data`
 */
export const getPrestamistas = () => api.get('/plataforma/prestamistas');

/**
 * Da de alta un prestamista con su configuración por defecto y su admin, que recibe la contraseña por mail.
 * @param {{ nombre: string, slug: string, emailAdmin: string, nombreResponsable?: string }} data - Datos del alta
 * @returns {Promise} Respuesta con el prestamista creado
 */
export const crearPrestamista = (data) => api.post('/plataforma/prestamistas', data);

/**
 * Cambia el nombre de un prestamista (el slug no se edita) y el mail de su admin: si cambia, el admin recibe ahí una
 * contraseña temporal nueva.
 * @param {number} id - Id del prestamista
 * @param {{ nombre: string, emailAdmin?: string }} data - Nombre nuevo y mail del admin
 * @returns {Promise} Respuesta con el prestamista actualizado
 */
export const editarPrestamista = (id, data) => api.put(`/plataforma/prestamistas/${id}`, data);

/**
 * Suspende un prestamista: sus usuarios no entran y sus sesiones dejan de valer.
 * @param {number} id - Id del prestamista
 * @returns {Promise} Respuesta con el prestamista actualizado
 */
export const suspenderPrestamista = (id) => api.post(`/plataforma/prestamistas/${id}/suspender`);

/**
 * Reactiva un prestamista suspendido.
 * @param {number} id - Id del prestamista
 * @returns {Promise} Respuesta con el prestamista actualizado
 */
export const reactivarPrestamista = (id) => api.post(`/plataforma/prestamistas/${id}/reactivar`);

/**
 * Le manda al admin del prestamista una contraseña temporal nueva.
 * @param {number} id - Id del prestamista
 * @returns {Promise}
 */
export const reenviarAccesoAdmin = (id) => api.post(`/plataforma/prestamistas/${id}/reenviar-acceso`);
