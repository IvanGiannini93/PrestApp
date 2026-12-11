import { createContext } from 'react';

/**
 * Contexto de autenticación (token y usuario de la sesión).
 * Vive aparte de `AuthContext.jsx` para que ese archivo exporte solo componentes (fast refresh de Vite).
 */
export const AuthContext = createContext(null);
