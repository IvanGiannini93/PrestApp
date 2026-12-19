import api from './axiosConfig';
import { getCliente } from './clienteApi';
import { contenidoDePagina } from '../utils/respuestas';

/**
 * API de gestión de préstamos.
 */

/**
 * Obtiene la lista de préstamos (paginada) filtrados por estado.
 * @param {number} page - Número de página
 * @param {number} size - Tamaño de página
 * @param {string} estado - Estado a filtrar (ACTIVO, EN_MORA, COMPLETADO, CANCELADO, TODOS)
 * @param {{ nombre?: string, apellido?: string, documento?: string }} [filtros] - Búsqueda por datos del cliente (en el servidor)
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
    },
  });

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

/** Estados de un préstamo que todavía tiene cuotas por cobrar. */
const VIGENTES = ['ACTIVO', 'EN_MORA'];

/**
 * Préstamo vigente (con cuotas) al que pertenece una cuota. Las próximas cuotas de Reportes no traen el préstamo:
 * se busca entre los del cliente por su documento.
 * @param {number} cuotaId - Cuota buscada
 * @param {string} documento - Documento del cliente
 * @returns {Promise<Object|null>} Préstamo con `cuotas`, o `null` si no aparece
 */
export const getPrestamoDeCuota = async (cuotaId, documento) => {
  const { filas } = contenidoDePagina((await getPrestamos(0, 100, 'TODOS', { documento })).data.data);
  for (const resumen of filas.filter((p) => VIGENTES.includes(p.estado))) {
    const prestamo = (await getPrestamo(resumen.id)).data.data;
    if (prestamo.cuotas?.some((c) => c.id === cuotaId)) return prestamo;
  }
  return null;
};

/**
 * Préstamos en mora con sus cuotas y el teléfono del cliente, para la lista de atrasadas de Inicio.
 * @returns {Promise<Array>} Préstamos con `cuotas` y `clienteTelefono`
 */
export const getPrestamosEnMora = async () => {
  const { filas } = contenidoDePagina((await getPrestamos(0, 100, 'EN_MORA')).data.data);
  const telefonos = new Map(
    await Promise.all(
      [...new Set(filas.map((p) => p.clienteId))].map((id) =>
        getCliente(id).then((res) => [id, res.data.data.telefono])
      )
    )
  );
  const prestamos = await Promise.all(filas.map((p) => getPrestamo(p.id).then((res) => res.data.data)));
  return prestamos.map((p) => ({ ...p, clienteTelefono: telefonos.get(p.clienteId) }));
};
