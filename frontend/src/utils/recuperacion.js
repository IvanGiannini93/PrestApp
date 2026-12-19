/**
 * Pedido de recuperación en curso, guardado en este dispositivo. El mail enlaza a `/recuperar-password` sin datos
 * (enlace con código: B9), y se abre en otra pestaña: con esto la pantalla sabe a quién se le mandó el código y va
 * directo a ingresarlo. Solo se guarda el usuario que la persona escribió, nunca el código ni la contraseña.
 */
const CLAVE = 'prestapp.recuperacion';

/** Cuánto se recuerda el pedido: lo que tarda en llegar y usarse un código. */
const DURACION_MS = 60 * 60 * 1000;

/**
 * Recuerda que se pidió un código para un usuario.
 * @param {string} usuario - Usuario o email escrito
 */
export function recordarPedido(usuario) {
  try {
    localStorage.setItem(CLAVE, JSON.stringify({ usuario, hasta: Date.now() + DURACION_MS }));
  } catch {
    // Sin almacenamiento (modo privado estricto): se vuelve a escribir el usuario, nada más.
  }
}

/**
 * Usuario de un pedido reciente, si hay.
 * @returns {string|null} Usuario, o `null` si no hay pedido o ya venció
 */
export function pedidoReciente() {
  try {
    const pedido = JSON.parse(localStorage.getItem(CLAVE) || 'null');
    return pedido && pedido.hasta > Date.now() ? pedido.usuario : null;
  } catch {
    return null;
  }
}

/** Olvida el pedido (al terminar la recuperación). */
export function olvidarPedido() {
  try {
    localStorage.removeItem(CLAVE);
  } catch {
    // Nada que limpiar.
  }
}
