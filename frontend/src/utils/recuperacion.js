/**
 * Pedido de recuperación en curso, guardado en este dispositivo. El mail enlaza a `/recuperar-password` sin datos
 * (enlace con código: B9), y se abre en otra pestaña: con esto la pantalla sabe a quién se le mandó el código y va
 * directo a ingresarlo. Solo se guarda el usuario que la persona escribió, nunca el código ni la contraseña.
 */
import { borrar, guardar, leer } from './almacenamiento';
import { slugDelPrestamista } from './prestamista';

/** Un pedido por prestamista: en desarrollo (`?prestamista=`) varios comparten el mismo origen. */
const clave = () => `prestapp.recuperacion.${slugDelPrestamista() || ''}`;

/** Cuánto se recuerda el pedido: lo que tarda en llegar y usarse un código. */
const DURACION_MS = 60 * 60 * 1000;

/**
 * Recuerda que se pidió un código para un usuario.
 * @param {string} usuario - Usuario o email escrito
 */
export const recordarPedido = (usuario) => guardar(clave(), { usuario, hasta: Date.now() + DURACION_MS });

/**
 * Usuario de un pedido reciente, si hay.
 * @returns {string|null} Usuario, o `null` si no hay pedido o ya venció
 */
export function pedidoReciente() {
  const pedido = leer(clave());
  return pedido?.hasta > Date.now() ? pedido.usuario : null;
}

/** Olvida el pedido (al terminar la recuperación). */
export const olvidarPedido = () => borrar(clave());
