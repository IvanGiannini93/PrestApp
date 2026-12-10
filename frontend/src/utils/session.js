/**
 * Ruta a la que va un usuario recién autenticado.
 * Con el cambio de contraseña pendiente, no puede ir a ningún otro lado.
 * @param {{ rol: string, debeCambiarPassword?: boolean }} user - Usuario de la sesión
 * @returns {string} Ruta inicial
 */
export function rutaInicial(user) {
  if (user?.debeCambiarPassword) {
    return '/cambiar-password-inicial';
  }
  return user?.rol === 'ADMIN' ? '/admin/dashboard' : '/cliente/mi-prestamo';
}

/**
 * Convierte la respuesta de login (o de cambio de contraseña) en token + usuario de sesión.
 * @param {Object} data - `response.data.data` del backend
 * @returns {{ token: string, user: Object }} Datos para `AuthContext.login`
 */
export function sesionDesdeRespuesta(data) {
  const { token, rol, username, displayName, debeCambiarPassword } = data;
  return { token, user: { username, rol, displayName, debeCambiarPassword: !!debeCambiarPassword } };
}
