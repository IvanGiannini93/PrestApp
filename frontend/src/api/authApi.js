import api from './axiosConfig';

/**
 * API de autenticación.
 * Maneja login para administradores y clientes.
 */

/**
 * Realiza el login con las credenciales proporcionadas.
 * @param {string} username - Nombre de usuario
 * @param {string} password - Contraseña
 * @param {string} [prestamista] - Slug del prestamista; sin subdominio (desarrollo) lo indica `?prestamista=` en la URL
 * @returns {Promise} Respuesta con token JWT y rol
 */
export const login = (username, password, prestamista) => {
  return api.post('/auth/login', { username, password, ...(prestamista ? { prestamista } : {}) });
};

/**
 * Obtiene el perfil del usuario logueado (`PerfilResponse`: username, rol, createdAt y, si es cliente,
 * nombre/apellido o razonSocial/responsable, documento, telefono, email).
 * @returns {Promise} Respuesta con el perfil en `data.data`
 */
export const getPerfil = () => api.get('/auth/perfil');

/**
 * Cambia la contraseña del usuario logueado.
 * @param {string} currentPassword - Contraseña actual
 * @param {string} newPassword - Contraseña nueva
 * @returns {Promise} Respuesta con una sesión nueva (token y datos del usuario)
 */
export const cambiarPassword = (currentPassword, newPassword) =>
  api.patch('/auth/cambiar-password', { currentPassword, newPassword });

/**
 * Pide un código de recuperación por mail. Responde igual exista o no el usuario.
 * @param {string} username - Usuario (email)
 * @param {string} [prestamista] - Slug del prestamista, si no sale del subdominio
 * @returns {Promise}
 */
export const recuperarPassword = (username, prestamista) =>
  api.post('/auth/recuperar-password', { username, ...(prestamista ? { prestamista } : {}) });

/**
 * Restablece la contraseña con el código recibido por mail.
 * @param {string} username - Usuario (email)
 * @param {string} token - Código de recuperación
 * @param {string} newPassword - Contraseña nueva
 * @param {string} [prestamista] - Slug del prestamista, si no sale del subdominio
 * @returns {Promise}
 */
export const resetearPassword = (username, token, newPassword, prestamista) =>
  api.post('/auth/reset-password', { username, token, newPassword, ...(prestamista ? { prestamista } : {}) });
