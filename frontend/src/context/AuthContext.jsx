import { useState, useCallback, useEffect } from 'react';
import { AuthContext } from './authContextValue';
import { olvidarTemporal } from '../utils/contrasenaTemporal';
import { borrarSesion, escucharSesion, guardarSesion, leerSesion } from '../utils/sesionGuardada';

/**
 * Proveedor del contexto de autenticación. La sesión sobrevive al cierre de la pestaña y se comparte entre pestañas
 * (`utils/sesionGuardada.js`): entrar o salir en una se refleja en las demás.
 * @param {Object} props - Props del componente
 * @param {React.ReactNode} props.children - Componentes hijos
 */
export function AuthProvider({ children }) {
  const [sesion, setSesion] = useState(leerSesion);

  useEffect(() => escucharSesion(setSesion), []);

  const login = useCallback((token, user) => {
    guardarSesion(token, user);
    setSesion({ token, user });
  }, []);

  const logout = useCallback(() => {
    olvidarTemporal();
    borrarSesion();
    setSesion(null);
  }, []);

  const user = sesion?.user ?? null;
  const token = sesion?.token ?? null;

  return (
    <AuthContext.Provider value={{ user, token, isAuthenticated: !!token, login, logout }}>
      {children}
    </AuthContext.Provider>
  );
}
