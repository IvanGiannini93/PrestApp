import { useState, useCallback } from 'react';
import { getPrestamos, getPrestamo, createPrestamo } from '../api/prestamoApi';
import { contenidoDePagina, mensajeDeError } from '../utils/respuestas';

/**
 * Hook personalizado para gestión de préstamos.
 * Provee estado y operaciones para préstamos.
 * @returns {Object} Estado y funciones de gestión de préstamos
 */
export function usePrestamos() {
  const [prestamos, setPrestamos] = useState([]);
  const [prestamoActual, setPrestamoActual] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [totalPages, setTotalPages] = useState(0);

  const fetchPrestamos = useCallback(async (page = 0, size = 20, estado = 'ACTIVO', filtros = {}) => {
    setLoading(true);
    setError(null);
    try {
      const response = await getPrestamos(page, size, estado, filtros);
      const { filas, totalPages: paginas } = contenidoDePagina(response.data.data);
      setPrestamos(filas);
      setTotalPages(paginas);
    } catch (err) {
      setError(mensajeDeError(err, 'Error al cargar préstamos'));
    } finally {
      setLoading(false);
    }
  }, []);

  const fetchPrestamo = useCallback(async (id) => {
    setLoading(true);
    setError(null);
    try {
      const response = await getPrestamo(id);
      setPrestamoActual(response.data.data);
    } catch (err) {
      setError(mensajeDeError(err, 'Error al cargar préstamo'));
    } finally {
      setLoading(false);
    }
  }, []);

  const addPrestamo = useCallback(async (data) => {
    setLoading(true);
    setError(null);
    try {
      const response = await createPrestamo(data);
      return response.data;
    } catch (err) {
      setError(mensajeDeError(err, 'Error al crear préstamo'));
      throw err;
    } finally {
      setLoading(false);
    }
  }, []);

  return {
    prestamos,
    prestamoActual,
    loading,
    error,
    totalPages,
    fetchPrestamos,
    fetchPrestamo,
    addPrestamo,
  };
}
