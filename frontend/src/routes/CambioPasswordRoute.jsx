import { Navigate } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import { rutaInicial } from '../utils/session';

/**
 * Ruta del cambio de contraseña obligatorio: solo para un usuario autenticado que lo tiene pendiente.
 */
function CambioPasswordRoute({ children }) {
  const { isAuthenticated, user } = useAuth();

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  if (!user?.debeCambiarPassword) {
    return <Navigate to={rutaInicial(user)} replace />;
  }

  return children;
}

export default CambioPasswordRoute;
