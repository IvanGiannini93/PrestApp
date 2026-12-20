/**
 * Contraseña temporal recién usada para entrar, guardada solo en memoria (una variable del módulo: no va a
 * `localStorage`, `sessionStorage` ni al historial). Sirve para que el cambio obligatorio del primer ingreso no la vuelva
 * a pedir. Si se recarga la página se pierde y se pide de nuevo.
 */
let temporal = null;

/**
 * Guarda la contraseña con que se entró, si el usuario tiene que cambiarla.
 * @param {string} contrasena - Contraseña temporal
 */
export const guardarTemporal = (contrasena) => {
  temporal = contrasena;
};

/**
 * Contraseña temporal recién usada.
 * @returns {string|null} La contraseña, o `null` si no hay
 */
export const contrasenaTemporal = () => temporal;

/** La olvida (al terminar el cambio o al salir). */
export const olvidarTemporal = () => {
  temporal = null;
};
