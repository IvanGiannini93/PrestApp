import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import Sidebar from './Sidebar';
import BarraInferior from './BarraInferior';
import Modal, { AccionesModal } from './Modal';
import Button from './Button';
import { navegacionDe } from './navegacion';

/**
 * Layout de las pantallas con sesión (panel del admin y del superadmin, portal del cliente). Desde 1024 px, barra
 * lateral; debajo, barra inferior. Las dos salen de la misma lista (`navegacion.js`). Márgenes de 16 px en celular y
 * 32 px en escritorio. Las pantallas sin sesión usan `PantallaPublica`.
 * @param {Object} props
 * @param {React.ReactNode} props.children - Contenido de la página
 */
function Layout({ children }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [confirmarCierre, setConfirmarCierre] = useState(false);
  const navegacion = navegacionDe(user?.rol);
  const pedirCierre = () => setConfirmarCierre(true);

  const cerrarSesion = () => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <div className="lg:flex lg:h-screen lg:overflow-hidden">
      <div className="hidden lg:block flex-shrink-0 overflow-y-auto">
        <Sidebar navegacion={navegacion} onCerrarSesion={pedirCierre} />
      </div>
      <main className="min-w-0 flex-1 lg:overflow-y-auto px-4 pt-6 pb-24 sm:px-6 lg:p-8">{children}</main>
      <BarraInferior navegacion={navegacion} onCerrarSesion={pedirCierre} />

      <Modal isOpen={confirmarCierre} onClose={() => setConfirmarCierre(false)} title="Cerrar sesión">
        <p className="text-texto-secundario">¿Querés cerrar la sesión?</p>
        <AccionesModal>
          <Button variant="secundario" onClick={() => setConfirmarCierre(false)}>
            Cancelar
          </Button>
          <Button variant="peligro" onClick={cerrarSesion}>
            Cerrar sesión
          </Button>
        </AccionesModal>
      </Modal>
    </div>
  );
}

export default Layout;
