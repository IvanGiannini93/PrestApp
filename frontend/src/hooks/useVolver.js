import { useCallback } from 'react';
import { useNavigate } from 'react-router-dom';

/**
 * Volver a la pantalla anterior conservando su estado (pestaña, filtros y página viven en la URL). Si se entró
 * directo (enlace, recarga en pestaña nueva), no hay a dónde volver y va a `porDefecto`.
 * @param {string} porDefecto - Ruta si no hay historial propio
 * @returns {Function} Vuelve atrás
 */
export function useVolver(porDefecto) {
  const navigate = useNavigate();
  return useCallback(() => {
    // React Router guarda en el historial la posición de cada entrada: 0 es la primera de la app.
    if (window.history.state?.idx > 0) navigate(-1);
    else navigate(porDefecto, { replace: true });
  }, [navigate, porDefecto]);
}
