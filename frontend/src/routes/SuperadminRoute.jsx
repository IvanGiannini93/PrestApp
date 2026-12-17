import { Navigate } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';

/**
 * Ruta protegida del panel de la plataforma: solo SUPERADMIN.
 * @param {Object} props - Props del componente
 * @param {React.ReactNode} props.children - Componentes hijos protegidos
 */
function SuperadminRoute({ children }) {
  const { isAuthenticated, user } = useAuth();

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  if (user?.debeCambiarPassword) {
    return <Navigate to="/cambiar-password-inicial" replace />;
  }

  if (user?.rol !== 'SUPERADMIN') {
    return <Navigate to="/login" replace />;
  }

  return children;
}

export default SuperadminRoute;
