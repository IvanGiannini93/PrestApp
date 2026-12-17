import { useState, useCallback } from 'react';
import {
  getPrestamistas,
  crearPrestamista,
  editarPrestamista,
  suspenderPrestamista,
  reactivarPrestamista,
  reenviarAccesoAdmin,
} from '../api/plataformaApi';

/**
 * Mensaje de error de una respuesta del backend: los de validación (`errors`) o el `message`.
 * @param {Object} err - Error de axios
 * @param {string} porDefecto - Mensaje si el backend no manda ninguno
 * @returns {string} Mensaje para mostrar
 */
function mensajeDeError(err, porDefecto) {
  const data = err.response?.data;
  if (data?.errors?.length > 0) {
    return data.errors.join('. ');
  }
  return data?.message || porDefecto;
}

/**
 * Hook del panel de la plataforma: lista de prestamistas y sus acciones (alta, edición, suspensión,
 * reactivación y reenvío del acceso). Cada acción lanza el error con `mensaje` para mostrarlo donde se pidió.
 * @returns {Object} Estado (`prestamistas`, `loading`, `error`) y funciones
 */
export function usePrestamistas() {
  const [prestamistas, setPrestamistas] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const fetchPrestamistas = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const response = await getPrestamistas();
      setPrestamistas(response.data.data || []);
    } catch (err) {
      setError(mensajeDeError(err, 'Error al cargar los prestamistas'));
    } finally {
      setLoading(false);
    }
  }, []);

  const ejecutar = useCallback(
    async (accion, porDefecto) => {
      try {
        const response = await accion();
        await fetchPrestamistas();
        return response.data;
      } catch (err) {
        throw new Error(mensajeDeError(err, porDefecto));
      }
    },
    [fetchPrestamistas]
  );

  const crear = useCallback(
    (data) => ejecutar(() => crearPrestamista(data), 'Error al crear el prestamista'),
    [ejecutar]
  );
  const editar = useCallback(
    (id, nombre) => ejecutar(() => editarPrestamista(id, nombre), 'Error al editar el prestamista'),
    [ejecutar]
  );
  const suspender = useCallback(
    (id) => ejecutar(() => suspenderPrestamista(id), 'Error al suspender el prestamista'),
    [ejecutar]
  );
  const reactivar = useCallback(
    (id) => ejecutar(() => reactivarPrestamista(id), 'Error al reactivar el prestamista'),
    [ejecutar]
  );
  const reenviarAcceso = useCallback(
    (id) => ejecutar(() => reenviarAccesoAdmin(id), 'Error al reenviar el acceso'),
    [ejecutar]
  );

  return { prestamistas, loading, error, fetchPrestamistas, crear, editar, suspender, reactivar, reenviarAcceso };
}
