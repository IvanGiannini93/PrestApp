import { useCallback, useEffect, useRef, useState } from 'react';
import { mensajeDeError } from '../utils/respuestas';

/**
 * Carga datos al montar (y cada vez que cambia `cargar`) con su estado de carga y de error.
 * Si falla, `datos` queda en null y `error` tiene el mensaje: la pantalla muestra el error, nunca un cero o un
 * «No hay…» inventados. Solo cuenta la última carga: una respuesta vieja no pisa a una nueva.
 * @param {Function} cargar - `() => Promise<datos>`; estable (función de módulo o `useCallback`)
 * @param {string} porDefecto - Mensaje si el backend no manda ninguno
 * @returns {{ datos: any, cargando: boolean, error: string|null, recargar: Function }} Estado de la carga
 */
export function useCarga(cargar, porDefecto = 'No se pudieron cargar los datos') {
  const [estado, setEstado] = useState({ datos: null, cargando: true, error: null });
  const ultima = useRef(0);

  const recargar = useCallback(async () => {
    ultima.current += 1;
    const esta = ultima.current;
    setEstado((previo) => ({ ...previo, cargando: true, error: null }));
    try {
      const datos = await cargar();
      if (esta === ultima.current) setEstado({ datos, cargando: false, error: null });
    } catch (err) {
      if (esta === ultima.current) setEstado({ datos: null, cargando: false, error: mensajeDeError(err, porDefecto) });
    }
  }, [cargar, porDefecto]);

  useEffect(() => {
    recargar();
  }, [recargar]);

  return { ...estado, recargar };
}
