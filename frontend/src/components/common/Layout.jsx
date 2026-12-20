import Sidebar from './Sidebar';
import BarraInferior from './BarraInferior';
import { useAuth } from '../../hooks/useAuth';
import { navegacionDe } from './navegacion';
import MarcaPrestamista from './MarcaPrestamista';
import { useMarca } from '../../hooks/useMarca';

/**
 * Layout de las pantallas con sesión (panel del admin y del superadmin, portal del cliente). Desde 1024 px, barra
 * lateral; debajo, barra inferior. Las dos salen de la misma lista (`navegacion.js`). Márgenes de 16 px en celular y
 * 32 px en escritorio. Las pantallas sin sesión usan `PantallaPublica`; el cierre de sesión está en Cuenta.
 * @param {Object} props
 * @param {React.ReactNode} props.children - Contenido de la página
 */
function Layout({ children }) {
  const { user } = useAuth();
  const { marca } = useMarca();
  const navegacion = navegacionDe(user?.rol);

  return (
    <div className="lg:flex lg:h-screen lg:overflow-hidden">
      <div className="hidden lg:block flex-shrink-0 overflow-y-auto">
        <Sidebar navegacion={navegacion} />
      </div>
      {marca && (
        // En celular no hay barra lateral: el prestamista va en un encabezado arriba.
        <header className="lg:hidden flex items-center border-b border-borde bg-superficie px-4 py-2 sm:px-6">
          <MarcaPrestamista nombre={marca.nombre} logo={marca.logo} />
        </header>
      )}
      <main className="min-w-0 flex-1 lg:overflow-y-auto px-4 pt-6 pb-24 sm:px-6 lg:p-8">{children}</main>
      <BarraInferior navegacion={navegacion} />
    </div>
  );
}

export default Layout;
