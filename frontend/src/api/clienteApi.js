import api from './axiosConfig';
import { contenidoDePagina } from '../utils/respuestas';

/**
 * API de gestión de clientes.
 */

/**
 * Obtiene la lista de clientes paginada.
 * @param {number} page - Número de página
 * @param {number} size - Tamaño de página
 * @returns {Promise} Página de clientes
 */
export const getClientes = (page = 0, size = 10) => api.get(`/clientes?page=${page}&size=${size}`);

/**
 * Obtiene un cliente por su ID.
 * @param {number} id - ID del cliente
 * @returns {Promise} Datos del cliente
 */
export const getCliente = (id) => api.get(`/clientes/${id}`);

/**
 * Registra un nuevo cliente.
 * @param {Object} data - Datos del cliente
 * @returns {Promise} Cliente creado
 */
export const createCliente = (data) => api.post('/clientes', data);

/**
 * Edita los datos de un cliente (los mismos del alta; el email es opcional).
 * @param {number|string} id - ID del cliente
 * @param {Object} data - Datos nuevos
 * @returns {Promise} Cliente actualizado
 */
export const updateCliente = (id, data) => api.put(`/clientes/${id}`, data);

/**
 * Genera un enlace de invitación nuevo para el cliente (anula los anteriores que no usó).
 * @param {number} id - ID del cliente
 * @returns {Promise} `{ url, expiraEn }`
 */
export const generarInvitacion = (id) => api.post(`/clientes/${id}/invitacion`);

/** Más clientes de los que tiene un prestamista individual: el backend acepta hasta 1000 por página. */
const TODOS = 1000;

/**
 * Todos los clientes del prestamista, en orden alfabético. Con todos en memoria se busca sin tildes y en cualquier
 * campo (nombre, comercio, documento) sin esperar a B6.
 * @returns {Promise<Array>} Clientes ordenados por nombre
 */
export const getTodosLosClientes = () =>
  getClientes(0, TODOS).then((res) =>
    contenidoDePagina(res.data.data).filas.sort((a, b) =>
      (a.nombreCompleto || a.razonSocial || '').localeCompare(b.nombreCompleto || b.razonSocial || '', 'es', {
        sensitivity: 'base',
      })
    )
  );
