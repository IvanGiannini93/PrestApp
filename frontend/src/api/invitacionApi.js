import api from './axiosConfig';

/**
 * API pública de invitaciones de clientes (el token del enlace es la credencial).
 */

/**
 * Datos de una invitación vigente: prestamista y usuario.
 * @param {string} token - Token del enlace
 * @returns {Promise} `{ prestamistaSlug, prestamistaNombre, username, nombre, expiraEn }`
 */
export const verInvitacion = (token) => api.get(`/invitaciones/${encodeURIComponent(token)}`);

/**
 * Primer ingreso: fija la contraseña elegida y abre la sesión.
 * @param {string} token - Token del enlace
 * @param {string} password - Contraseña nueva
 * @returns {Promise} Sesión, igual que el login
 */
export const aceptarInvitacion = (token, password) =>
  api.post(`/invitaciones/${encodeURIComponent(token)}/aceptar`, { password });
