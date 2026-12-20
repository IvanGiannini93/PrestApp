import api from './axiosConfig';
import { contenidoDePagina } from '../utils/respuestas';

/**
 * API de gestión de préstamos.
 */

/**
 * Obtiene la lista de préstamos (paginada) filtrados por estado.
 * @param {number} page - Número de página
 * @param {number} size - Tamaño de página
 * @param {string} estado - Estado a filtrar (ACTIVO, EN_MORA, COMPLETADO, CANCELADO, TODOS)
 * @param {{ nombre?: string, apellido?: string, documento?: string, orden?: string }} [filtros] - Búsqueda por datos del
 *   cliente (en el servidor) y orden: RECIENTES (por defecto) o VENCIMIENTO (próxima cuota impaga primero)
 * @returns {Promise} Lista paginada de préstamos
 */
export const getPrestamos = (page = 0, size = 20, estado = 'ACTIVO', filtros = {}) =>
  api.get('/prestamos', {
    params: {
      page,
      size,
      estado,
      nombre: filtros.nombre || undefined,
      apellido: filtros.apellido || undefined,
      documento: filtros.documento || undefined,
      orden: filtros.orden || undefined,
    },
  });

/**
 * Búsqueda de préstamos con un solo texto. El backend filtra por nombre, apellido y documento por separado (B6 lo
 * unificará): con dígitos busca por documento; con una palabra, por nombre y, si no hay ninguno, por apellido; con
 * varias, la primera es el nombre y el resto el apellido.
 * @param {number} page - Página (desde 0)
 * @param {number} size - Tamaño de página
 * @param {string} estado - Estado a filtrar o TODOS
 * @param {string} texto - Lo que escribió el usuario (vacío: sin búsqueda)
 * @param {string} [orden] - RECIENTES o VENCIMIENTO
 * @returns {Promise} Respuesta paginada, como `getPrestamos`
 */
export const buscarPrestamos = async (page, size, estado, texto = '', orden) => {
  const limpio = texto.trim();
  if (/^\d[\d.\s-]*$/.test(limpio)) {
    return getPrestamos(page, size, estado, { documento: limpio.replace(/\D/g, ''), orden });
  }
  const [primera, ...resto] = limpio.split(/\s+/);
  if (resto.length > 0) return getPrestamos(page, size, estado, { nombre: primera, apellido: resto.join(' '), orden });
  const porNombre = await getPrestamos(page, size, estado, { nombre: primera, orden });
  if (!primera || contenidoDePagina(porNombre.data.data).filas.length > 0 || page > 0) return porNombre;
  return getPrestamos(page, size, estado, { apellido: primera, orden });
};

/**
 * Obtiene el detalle de un préstamo con sus cuotas.
 * @param {number} id - ID del préstamo
 * @returns {Promise} Detalle del préstamo
 */
export const getPrestamo = (id) => api.get(`/prestamos/${id}`);

/**
 * Crea un nuevo préstamo.
 * @param {Object} data - Datos del préstamo
 * @returns {Promise} Préstamo creado con cuotas generadas
 */
export const createPrestamo = (data) => api.post('/prestamos', data);

/**
 * Cancela un préstamo: sus cuotas impagas pasan a CANCELADA.
 * @param {number} id - ID del préstamo
 * @returns {Promise} Respuesta con el préstamo cancelado
 */
export const cancelarPrestamo = (id) => api.patch(`/prestamos/${id}/cancelar`);
