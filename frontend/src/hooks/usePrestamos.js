import { useState, useCallback, useRef } from 'react';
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
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [totalPages, setTotalPages] = useState(0);
  // Cada búsqueda tiene un número: si llega la respuesta de una anterior (se escribió rápido), se ignora.
  const ultimoPedido = useRef(0);

  const fetchPrestamos = useCallback(async (page = 0, size = 20, estado = 'ACTIVO', texto = '', orden) => {
    const pedido = ++ultimoPedido.current;
    setLoading(true);
    setError(null);
    try {
      const response = await getPrestamos(page, size, estado, { q: texto, orden });
      if (pedido !== ultimoPedido.current) return;
      const { filas, totalPages: paginas } = contenidoDePagina(response.data.data);
      setPrestamos(filas);
      setTotalPages(paginas);
    } catch (err) {
      if (pedido === ultimoPedido.current) setError(mensajeDeError(err, 'No se pudieron cargar los préstamos'));
    } finally {
      if (pedido === ultimoPedido.current) setLoading(false);
    }
  }, []);

  const fetchPrestamo = useCallback(async (id) => {
    setLoading(true);
    setError(null);
    try {
      const response = await getPrestamo(id);
      setPrestamoActual(response.data.data);
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo cargar el préstamo'));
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
