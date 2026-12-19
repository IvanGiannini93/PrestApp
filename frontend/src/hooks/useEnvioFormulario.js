import { useCallback, useState } from 'react';
import { erroresPorCampo } from '../utils/respuestas';

/**
 * Envío de un formulario con los errores del servidor adentro: cada mensaje va junto a su campo (ver
 * `erroresPorCampo`) y el foco pasa al primero con error; el resto queda como error general del formulario.
 * @param {Object<string, string[]>} claves - Campo → palabras que lo identifican en el mensaje (constante de módulo)
 * @param {string} porDefecto - Mensaje general si el backend no manda ninguno
 * @returns {{ errores: Object, setErrores: Function, errorGeneral: string|null, enviar: Function }}
 *   `enviar(accion)` ejecuta la acción (una promesa) y, si falla, carga los errores
 */
export function useEnvioFormulario(claves, porDefecto) {
  const [errores, setErrores] = useState({});
  const [errorGeneral, setErrorGeneral] = useState(null);

  const enviar = useCallback(
    async (accion) => {
      setErrorGeneral(null);
      try {
        await accion();
      } catch (err) {
        const { campos, general } = erroresPorCampo(err, claves, porDefecto);
        setErrores(campos);
        setErrorGeneral(general);
        const primero = Object.keys(campos)[0];
        if (primero) requestAnimationFrame(() => document.getElementById(primero)?.focus());
      }
    },
    [claves, porDefecto]
  );

  return { errores, setErrores, errorGeneral, enviar };
}
