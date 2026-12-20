import { borrar, guardar, leer } from './almacenamiento';

/**
 * Sesión guardada en `localStorage`: sobrevive al cierre de la pestaña y la comparten todas las pestañas del mismo
 * subdominio. Sigue acotada por el vencimiento del token (lo fija el backend): una sesión vencida se descarta al leerla.
 */
const CLAVE = 'prestapp.sesion';

/**
 * Si el token ya venció, según su `exp`. Un token que no se puede leer se da por bueno: lo rechaza el backend (401).
 * @param {string} token - JWT
 * @returns {boolean} Si venció
 */
function vencido(token) {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const { exp } = JSON.parse(atob(payload));
    return typeof exp === 'number' && exp * 1000 <= Date.now();
  } catch {
    return false;
  }
}

/**
 * Sesión vigente, si hay.
 * @returns {{ token: string, user: Object }|null} Token y usuario, o `null` si no hay o venció
 */
export function leerSesion() {
  const sesion = leer(CLAVE);
  if (!sesion?.token) return null;
  if (vencido(sesion.token)) {
    borrar(CLAVE);
    return null;
  }
  return sesion;
}

/**
 * Guarda la sesión (al entrar o al recibir un token nuevo).
 * @param {string} token - JWT
 * @param {Object} user - Usuario de la sesión
 */
export const guardarSesion = (token, user) => guardar(CLAVE, { token, user });

/** Termina la sesión en todas las pestañas. */
export const borrarSesion = () => borrar(CLAVE);

/**
 * Avisa cuando otra pestaña entra, sale o cambia la sesión.
 * @param {(sesion: Object|null) => void} alCambiar - Recibe la sesión vigente, o `null` si se cerró
 * @returns {Function} Deja de escuchar
 */
export function escucharSesion(alCambiar) {
  const escuchar = (evento) => {
    if (evento.key === CLAVE || evento.key === null) alCambiar(leerSesion());
  };
  window.addEventListener('storage', escuchar);
  return () => window.removeEventListener('storage', escuchar);
}
