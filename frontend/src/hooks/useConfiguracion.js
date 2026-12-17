import { useState, useCallback, useEffect } from 'react';
import { getConfiguracion, actualizarConfiguracion } from '../api/configuracionApi';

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
      setError(err.response?.data?.message || 'Error al cargar la configuración');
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
      const respuesta = err.response?.data;
      const mensaje =
        respuesta?.errors?.length > 0
          ? respuesta.errors.join('. ')
          : respuesta?.message || 'Error al guardar la configuración';
      throw new Error(mensaje);
    }
  }, []);

  useEffect(() => {
    recargar();
  }, [recargar]);

  return { configuracion, loading, error, recargar, guardar };
}
