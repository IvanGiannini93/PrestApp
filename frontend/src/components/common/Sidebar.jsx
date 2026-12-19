import { useState } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import Modal from './Modal';
import Button from './Button';
import logo from '../../resources/logos/logo.png';
import { rutaInicial } from '../../utils/session';

/**
 * Sidebar de navegación lateral.
 * Estilo moderno con highlight tipo borde izquierdo.
 */
function Sidebar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [logoLoaded, setLogoLoaded] = useState(false);
  const [showLogoutModal, setShowLogoutModal] = useState(false);

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  const homeRoute = rutaInicial(user);

  const adminLinks = [
    { to: '/admin/dashboard', label: 'Home', icon: '🏠' },
    { to: '/admin/clientes', label: 'Clientes', icon: '👥' },
    { to: '/admin/prestamos', label: 'Préstamos', icon: '💰' },
    { to: '/admin/reportes', label: 'Reportes', icon: '📈' },
    { to: '/admin/configuracion', label: 'Configuración', icon: '⚙️' },
  ];

  const plataformaLinks = [{ to: '/plataforma/prestamistas', label: 'Prestamistas', icon: '🏢' }];

  const clienteLinks = [
    { to: '/cliente/mi-prestamo', label: 'Home', icon: '🏠' },
    { to: '/cliente/historial', label: 'Historial', icon: '📋' },
  ];

  const links = { SUPERADMIN: plataformaLinks, ADMIN: adminLinks }[user?.rol] || clienteLinks;
  // Prefijo de las rutas de cuenta (perfil y cambio de contraseña) de cada rol.
  const cuenta = { SUPERADMIN: '/plataforma', ADMIN: '/admin' }[user?.rol] || '/cliente';
  const subtitulo = { SUPERADMIN: 'Panel Plataforma', ADMIN: 'Panel Administrador' }[user?.rol] || 'Portal Cliente';

  const linkClass = ({ isActive }) =>
    `flex items-center gap-3 px-5 py-3.5 text-apoyo font-medium transition-all border-l-[3px] ${
      isActive
        ? 'border-l-marca bg-marca-suave text-marca-fuerte'
        : 'border-l-transparent text-texto-secundario hover:text-texto hover:bg-fondo-suave'
    }`;

  const accountLinkClass = ({ isActive }) =>
    `flex items-center gap-3 px-5 py-3 text-apoyo transition-all border-l-[3px] ${
      isActive
        ? 'border-l-marca bg-marca-suave text-marca-fuerte font-medium'
        : 'border-l-transparent text-texto-secundario hover:text-texto-secundario hover:bg-fondo-suave'
    }`;

  return (
    <aside className="w-64 bg-superficie border-r border-borde min-h-screen flex flex-col">
      {/* Logo */}
      <div className="px-6 py-7 flex flex-col items-center cursor-pointer" onClick={() => navigate(homeRoute)}>
        <div className="h-16 mb-2 flex items-center justify-center">
          <img
            src={logo}
            alt="PrestApp"
            className={`h-16 w-auto transition-opacity duration-200 ${logoLoaded ? 'opacity-100' : 'opacity-0'}`}
            onLoad={() => setLogoLoaded(true)}
          />
        </div>
        {user?.prestamista && (
          <p className="text-apoyo font-semibold text-texto text-center leading-tight mb-1">{user.prestamista}</p>
        )}
        <p className="text-minimo text-texto-secundario uppercase tracking-wider">{subtitulo}</p>
      </div>

      {/* Separador sutil */}
      <div className="mx-5 border-t border-borde"></div>

      {/* Navegación principal */}
      <nav className="flex-1 py-4 space-y-0.5">
        {links.map((link) => (
          <NavLink key={link.to} to={link.to} className={linkClass}>
            <span className="text-cuerpo">{link.icon}</span>
            <span>{link.label}</span>
          </NavLink>
        ))}
      </nav>

      {/* Separador */}
      <div className="mx-5 border-t border-borde"></div>

      {/* Opciones de cuenta */}
      <div className="py-3">
        <NavLink to={`${cuenta}/perfil`} className={accountLinkClass}>
          <span>👤</span>
          <span>Perfil</span>
        </NavLink>
        <NavLink to={`${cuenta}/cambiar-password`} className={accountLinkClass}>
          <span>🔒</span>
          <span>Cambiar contraseña</span>
        </NavLink>
        <button
          onClick={() => setShowLogoutModal(true)}
          className="flex items-center gap-3 px-5 py-3 text-apoyo text-peligro hover:text-peligro-fuerte hover:bg-error-fondo w-full text-left transition-all border-l-[3px] border-l-transparent"
        >
          <span>🚪</span>
          <span>Cerrar sesión</span>
        </button>
      </div>

      {/* Modal de confirmación de logout */}
      <Modal isOpen={showLogoutModal} onClose={() => setShowLogoutModal(false)} title="Cerrar sesión">
        <p className="text-texto-secundario mb-6">¿Estás seguro que querés cerrar sesión?</p>
        <div className="flex gap-3 justify-end">
          <Button variant="secondary" onClick={() => setShowLogoutModal(false)}>
            Cancelar
          </Button>
          <Button variant="danger" onClick={handleLogout}>
            Cerrar sesión
          </Button>
        </div>
      </Modal>

      {/* Usuario actual */}
      <div className="px-5 py-4 border-t border-borde bg-fondo">
        <p className="text-minimo text-texto-secundario uppercase tracking-wider">Sesión activa</p>
        <p className="text-apoyo font-medium text-texto truncate mt-0.5">{user?.username}</p>
      </div>
    </aside>
  );
}

export default Sidebar;
