import { useState, useCallback } from 'react';
import { getClientes, createCliente } from '../api/clienteApi';
import { contenidoDePagina, mensajeDeError } from '../utils/respuestas';

/**
 * Hook personalizado para gestión de clientes con paginación.
 * @returns {Object} Estado y funciones de gestión de clientes
 */
export function useClientes() {
  const [clientes, setClientes] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [totalPages, setTotalPages] = useState(0);

  const fetchClientes = useCallback(async (page = 0, size = 10) => {
    setLoading(true);
    setError(null);
    try {
      const response = await getClientes(page, size);
      const { filas, totalPages: paginas } = contenidoDePagina(response.data.data);
      setClientes(filas);
      setTotalPages(paginas);
    } catch (err) {
      setError(mensajeDeError(err, 'Error al cargar clientes'));
    } finally {
      setLoading(false);
    }
  }, []);

  const addCliente = useCallback(async (data) => {
    setLoading(true);
    setError(null);
    try {
      const response = await createCliente(data);
      return response.data;
    } catch (err) {
      setError(mensajeDeError(err, 'Error al crear cliente'));
      throw err;
    } finally {
      setLoading(false);
    }
  }, []);

  return { clientes, loading, error, totalPages, fetchClientes, addCliente };
}
