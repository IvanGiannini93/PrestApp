import { useState, useCallback } from 'react';
import {
  getPrestamistas,
  crearPrestamista,
  editarPrestamista,
  suspenderPrestamista,
  reactivarPrestamista,
  reenviarAccesoAdmin,
} from '../api/plataformaApi';
import { mensajeDeError } from '../utils/respuestas';

/**
 * Hook del panel de la plataforma: lista de prestamistas y sus acciones (alta, edición, suspensión,
 * reactivación y reenvío del acceso). Cada acción lanza el error con `mensaje` para mostrarlo donde se pidió.
 * @returns {Object} Estado (`prestamistas`, `loading`, `error`) y funciones
 */
export function usePrestamistas() {
  const [prestamistas, setPrestamistas] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const fetchPrestamistas = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const response = await getPrestamistas();
      setPrestamistas(response.data.data || []);
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudieron cargar los prestamistas'));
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
    (data) => ejecutar(() => crearPrestamista(data), 'No se pudo crear el prestamista'),
    [ejecutar]
  );
  const editar = useCallback(
    (id, nombre) => ejecutar(() => editarPrestamista(id, nombre), 'No se pudo editar el prestamista'),
    [ejecutar]
  );
  const suspender = useCallback(
    (id) => ejecutar(() => suspenderPrestamista(id), 'No se pudo suspender el prestamista'),
    [ejecutar]
  );
  const reactivar = useCallback(
    (id) => ejecutar(() => reactivarPrestamista(id), 'No se pudo reactivar el prestamista'),
    [ejecutar]
  );
  const reenviarAcceso = useCallback(
    (id) => ejecutar(() => reenviarAccesoAdmin(id), 'No se pudo reenviar el acceso'),
    [ejecutar]
  );

  return { prestamistas, loading, error, fetchPrestamistas, crear, editar, suspender, reactivar, reenviarAcceso };
}
