import { useCallback, useEffect, useMemo, useState } from 'react';
import { getMarca } from '../api/prestamistaApi';
import { useAuth } from '../hooks/useAuth';
import { aplicarColorDeMarca } from '../utils/colorDeMarca';
import { MarcaContext } from './marcaContextValue';

/**
 * Marca del prestamista de la sesión (nombre, color y logo) para el panel y el portal. La pide al entrar y cada vez
 * que cambia la sesión, así que un cambio del admin le llega al cliente sin volver a entrar. Sin sesión (o para el
 * superadmin) vuelve al verde de PrestApp; el login pinta la del prestamista por su cuenta.
 * @param {Object} props
 * @param {React.ReactNode} props.children - Componentes hijos
 */
export function MarcaProvider({ children }) {
  const { token, user } = useAuth();
  const conPrestamista = !!token && !!user?.prestamista;
  const [marca, setMarca] = useState(null);

  const actualizarMarca = useCallback((nueva) => {
    setMarca(nueva);
    aplicarColorDeMarca(nueva?.color);
  }, []);

  useEffect(() => {
    if (!conPrestamista) {
      actualizarMarca(null);
      return undefined;
    }
    let vigente = true;
    getMarca()
      .then((res) => vigente && actualizarMarca(res.data.data))
      // Sin marca, el panel sigue con el nombre de la sesión y el verde: no vale un error en pantalla.
      .catch(() => {});
    return () => {
      vigente = false;
    };
  }, [conPrestamista, token, actualizarMarca]);

  // Mientras carga, el nombre de la sesión: el encabezado nunca queda vacío.
  const nombreDeSesion = conPrestamista ? user.prestamista : null;
  const visible = useMemo(
    () => (nombreDeSesion ? { ...marca, nombre: marca?.nombre ?? nombreDeSesion } : null),
    [marca, nombreDeSesion]
  );
  const valor = useMemo(() => ({ marca: visible, actualizarMarca }), [visible, actualizarMarca]);
  return <MarcaContext.Provider value={valor}>{children}</MarcaContext.Provider>;
}
