import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { ChevronRight, Lock, LogOut, User } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { useCarga } from '../hooks/useCarga';
import Button from '../components/common/Button';
import Contenido from '../components/common/Contenido';
import Esqueleto from '../components/common/Esqueleto';
import Modal, { AccionesModal } from '../components/common/Modal';
import { getPerfil } from '../api/authApi';
import { formatDate } from '../utils/formatters';

/**
 * Nombre a mostrar: razón social (empresa), nombre y apellido (persona) o, si no hay datos de cliente, el usuario.
 * @param {Object} perfil - `PerfilResponse` del backend
 * @returns {string}
 */
const nombreVisible = (perfil) =>
  perfil.razonSocial || [perfil.nombre, perfil.apellido].filter(Boolean).join(' ') || perfil.username;

const cargarPerfil = () => getPerfil().then((res) => res.data.data);

/**
 * Dato de la cuenta: etiqueta y valor.
 * @param {Object} props
 * @param {string} props.etiqueta - Qué es
 * @param {React.ReactNode} props.children - El valor
 */
function Dato({ etiqueta, children }) {
  return (
    <div className="flex justify-between gap-4 py-2">
      <dt className="text-apoyo text-texto-secundario">{etiqueta}</dt>
      <dd className="text-apoyo font-medium text-texto text-right break-all">{children}</dd>
    </div>
  );
}

/**
 * Cuenta (los tres roles, `<rol>/cuenta`): datos de la persona, cambio de contraseña y cierre de sesión, en una sola
 * entrada de la navegación.
 */
function CuentaPage() {
  const { logout } = useAuth();
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const [confirmarCierre, setConfirmarCierre] = useState(false);
  const { datos: perfil, cargando, error, recargar } = useCarga(cargarPerfil, 'No se pudieron cargar tus datos');
  // Las rutas de cuenta de cada rol comparten prefijo: /admin/cuenta → /admin/cambiar-password.
  const rutaContrasena = pathname.replace(/\/cuenta$/, '/cambiar-password');

  const cerrarSesion = () => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <div className="max-w-lg space-y-6">
      <h1 className="text-titulo text-texto">Cuenta</h1>

      <section className="bg-superficie border border-borde rounded-tarjeta p-6">
        <Contenido
          cargando={cargando}
          error={error}
          onReintentar={recargar}
          esqueleto={<Esqueleto filas={4} alto="h-8" />}
        >
          {perfil && (
            <>
              <div className="flex items-center gap-4 mb-4">
                <div className="w-14 h-14 shrink-0 rounded-full bg-marca-suave flex items-center justify-center">
                  <User size={28} className="text-marca" aria-hidden="true" />
                </div>
                <div className="min-w-0">
                  <p className="text-seccion text-texto">{nombreVisible(perfil)}</p>
                  {perfil.responsable && <p className="text-apoyo text-texto-secundario">{perfil.responsable}</p>}
                </div>
              </div>
              <dl className="border-t border-borde pt-2 divide-y divide-borde">
                <Dato etiqueta="Usuario">{perfil.username}</Dato>
                {perfil.documento && <Dato etiqueta="Documento">{perfil.documento}</Dato>}
                {perfil.email && <Dato etiqueta="Email">{perfil.email}</Dato>}
                {perfil.telefono && <Dato etiqueta="Teléfono">{perfil.telefono}</Dato>}
                <Dato etiqueta="Miembro desde">{formatDate(perfil.createdAt)}</Dato>
              </dl>
            </>
          )}
        </Contenido>
      </section>

      <section className="bg-superficie border border-borde rounded-tarjeta divide-y divide-borde">
        <Link
          to={rutaContrasena}
          className="flex items-center gap-3 px-6 min-h-14 text-cuerpo text-texto hover:bg-fondo-suave rounded-t-tarjeta"
        >
          <Lock size={20} aria-hidden="true" />
          <span className="flex-1">Cambiar contraseña</span>
          <ChevronRight size={20} className="text-texto-secundario" aria-hidden="true" />
        </Link>
        <button
          type="button"
          onClick={() => setConfirmarCierre(true)}
          className="flex w-full items-center gap-3 px-6 min-h-14 text-cuerpo text-peligro hover:bg-error-fondo rounded-b-tarjeta"
        >
          <LogOut size={20} aria-hidden="true" />
          Cerrar sesión
        </button>
      </section>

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

export default CuentaPage;
