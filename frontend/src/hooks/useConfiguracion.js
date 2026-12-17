import { useState, useCallback, useEffect } from 'react';
import { getConfiguracion, actualizarConfiguracion } from '../api/configuracionApi';
import { mensajeDeError } from '../utils/respuestas';

/**
 * Hook de la configuración del prestamista (solo admin). La carga al montarse.
 * @returns {Object} `configuracion`, `loading`, `error`, `recargar` y `guardar` (lanza un Error con el mensaje del
 *   backend si no se pudo guardar)
 */
export function useConfiguracion() {
  const [configuracion, setConfiguracion] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const recargar = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const response = await getConfiguracion();
      setConfiguracion(response.data.data);
    } catch (err) {
      setError(mensajeDeError(err, 'Error al cargar la configuración'));
    } finally {
      setLoading(false);
    }
  }, []);

  const guardar = useCallback(async (data) => {
    try {
      const response = await actualizarConfiguracion(data);
      setConfiguracion(response.data.data);
      return response.data.data;
    } catch (err) {
      throw new Error(mensajeDeError(err, 'Error al guardar la configuración'));
    }
  }, []);

  useEffect(() => {
    recargar();
  }, [recargar]);

  return { configuracion, loading, error, recargar, guardar };
}
