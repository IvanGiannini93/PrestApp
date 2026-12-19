import { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';

/**
 * Formulario de alta que se abre también desde la URL (`?nuevo=true`): lo usan los accesos de Inicio y el botón
 * (+) de la barra inferior. Al abrirlo saca el parámetro, así volver a tocar el acceso lo abre de nuevo.
 * @returns {{ abierto: boolean, abrir: Function, cerrar: Function }} Estado del formulario
 */
export function useFormularioNuevo() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [abierto, setAbierto] = useState(false);

  useEffect(() => {
    if (searchParams.get('nuevo') !== 'true') return;
    setAbierto(true);
    const sinNuevo = new URLSearchParams(searchParams);
    sinNuevo.delete('nuevo');
    setSearchParams(sinNuevo, { replace: true });
  }, [searchParams, setSearchParams]);

  const abrir = useCallback(() => setAbierto(true), []);
  const cerrar = useCallback(() => setAbierto(false), []);
  return { abierto, abrir, cerrar };
}
