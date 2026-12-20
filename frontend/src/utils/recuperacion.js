/**
 * Recuperación de contraseña. El botón del mail abre `/recuperar-password#codigo=…&usuario=…`: con eso se elige la
 * contraseña nueva en un paso (`datosDelEnlace`). Si el código se escribe a mano, el pedido en curso queda guardado
 * en este dispositivo para ir directo a ingresarlo; solo se guarda el usuario escrito, nunca el código ni la
 * contraseña.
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

/**
 * Código y usuario del enlace del mail. Van en el fragmento (`#`), que el navegador no manda al servidor.
 * @param {string} [hash] - Fragmento de la URL (por defecto, el de la página)
 * @returns {{ codigo: string, usuario: string }|null} Datos del enlace, o `null` si no vino del mail
 */
export function datosDelEnlace(hash = window.location.hash) {
  const datos = new URLSearchParams(hash.replace(/^#/, ''));
  const codigo = datos.get('codigo');
  const usuario = datos.get('usuario');
  return codigo && usuario ? { codigo, usuario } : null;
}

/** Saca el código de la barra de direcciones (y del historial), sin recargar. */
export const borrarEnlaceDeLaBarra = () =>
  window.history.replaceState(window.history.state, '', window.location.pathname + window.location.search);

/** Olvida el pedido (al terminar la recuperación). */
export const olvidarPedido = () => borrar(clave());
