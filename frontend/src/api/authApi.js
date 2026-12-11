import api from './axiosConfig';

/**
 * API de autenticación.
 * Maneja login para administradores y clientes.
 */

/**
 * Realiza el login con las credenciales proporcionadas.
 * @param {string} username - Nombre de usuario
 * @param {string} password - Contraseña
 * @returns {Promise} Respuesta con token JWT y rol
 */
export const login = (username, password) => {
  return api.post('/auth/login', { username, password });
};

/**
 * Obtiene el perfil del usuario logueado (`PerfilResponse`: username, rol, createdAt y, si es cliente,
 * nombre/apellido o razonSocial/responsable, documento, telefono, email).
 * @returns {Promise} Respuesta con el perfil en `data.data`
 */
export const getPerfil = () => api.get('/auth/perfil');
