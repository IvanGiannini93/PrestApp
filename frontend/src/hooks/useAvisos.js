import { useContext } from 'react';
import { AvisosContext } from '../context/avisosContextValue';

/**
 * Avisos flotantes para confirmar una acción o informar un error que no corresponde a un formulario.
 * `avisar(mensaje, { tipo: 'exito' | 'error', accion: { etiqueta, onClick } })`.
 * @returns {{ avisar: Function }} Función para mostrar un aviso
 * @throws {Error} Si se usa fuera del AvisosProvider
 */
export function useAvisos() {
  const context = useContext(AvisosContext);
  if (!context) {
    throw new Error('useAvisos debe usarse dentro de un AvisosProvider');
  }
  return context;
}
