import api from './axiosConfig';

/**
 * API del portal del cliente. Todo se filtra en el backend por el cliente del token.
 */

/**
 * Cuotas impagas de los préstamos vigentes del cliente, por fecha de vencimiento.
 * @returns {Promise} Respuesta con la lista de cuotas
 */
export const getMisCuotas = () => api.get('/mis-cuotas');

/**
 * Pagos del cliente, también los anulados (con su motivo), del más reciente al más viejo.
 * @returns {Promise} Lista de pagos (`id` = número de comprobante, `medioPago`, `anulado`...)
 */
export const getMisPagos = () => api.get('/mis-pagos');

/**
 * Cómo contactar al prestamista y cómo pagarle.
 * @returns {Promise} `{ nombre, telefono, aliasPago }` (teléfono y alias pueden faltar)
 */
export const getMiPrestamista = () => api.get('/mi-prestamista');

/**
 * Préstamos vigentes (activos o en mora) del cliente.
 * @returns {Promise} Respuesta con la lista de préstamos
 */
export const getMiPrestamo = () => api.get('/mi-prestamo');

/**
 * Detalle de un préstamo del cliente, con sus cuotas.
 * @param {number} id - ID del préstamo
 * @returns {Promise} Respuesta con el préstamo
 */
export const getMiPrestamoDetalle = (id) => api.get(`/mi-prestamo/${id}`);

/**
 * Préstamos del cliente en un estado, del más nuevo al más viejo.
 * @param {string} [estado='COMPLETADO'] - COMPLETADO o CANCELADO
 * @returns {Promise} Respuesta con la lista de préstamos
 */
export const getMiHistorial = (estado = 'COMPLETADO') => api.get('/mi-historial', { params: { estado } });

/**
 * Detalle de cada préstamo de una lista, con sus cuotas ordenadas por número.
 * @param {Array} prestamos - Préstamos sin cuotas (de `getMiPrestamo` o `getMiHistorial`)
 * @returns {Promise<Array>} Los mismos préstamos, con `cuotas`
 */
export const conCuotas = (prestamos) =>
  Promise.all(
    prestamos.map((p) =>
      getMiPrestamoDetalle(p.id).then((res) => {
        const detalle = res.data.data;
        return { ...detalle, cuotas: [...(detalle.cuotas || [])].sort((a, b) => a.numeroCuota - b.numeroCuota) };
      })
    )
  );

/**
 * Préstamos vigentes del cliente con sus cuotas.
 * @returns {Promise<Array>} Préstamos con `cuotas`
 */
export const getMisPrestamosVigentes = async () => conCuotas((await getMiPrestamo()).data.data || []);
