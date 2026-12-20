import { useCallback, useState } from 'react';
import { getConfiguracion, actualizarConfiguracion } from '../api/configuracionApi';
import { useCarga } from './useCarga';

const cargarConfiguracion = () => getConfiguracion().then((res) => res.data.data);

/**
 * Hook de la configuración del prestamista (solo admin). La carga al montarse.
 * @returns {Object} `configuracion`, `loading`, `error`, `recargar` y `guardar` (si falla, relanza el error de axios:
 *   el formulario reparte sus mensajes entre los campos)
 */
export function useConfiguracion() {
  const {
    datos,
    cargando,
    error,
    recargar: recargarDatos,
  } = useCarga(cargarConfiguracion, 'No se pudo cargar la configuración');
  // Lo último guardado, hasta la próxima recarga: evita volver a pedir lo que el backend ya devolvió.
  const [guardada, setGuardada] = useState(null);

  const recargar = useCallback(() => {
    setGuardada(null);
    return recargarDatos();
  }, [recargarDatos]);

  const guardar = useCallback(async (data) => {
    const response = await actualizarConfiguracion(data);
    setGuardada(response.data.data);
    return response.data.data;
  }, []);

  return { configuracion: guardada ?? datos, loading: cargando, error, recargar, guardar };
}
