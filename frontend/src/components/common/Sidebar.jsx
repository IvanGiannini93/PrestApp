import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { LogOut } from 'lucide-react';
import { useAuth } from '../../hooks/useAuth';
import EnlaceNav from './EnlaceNav';
import logo from '../../resources/logos/logo.png';
import { rutaInicial } from '../../utils/session';

/**
 * Barra lateral (desde 1024 px): marca, secciones, cuenta y sesión.
 * @param {Object} props
 * @param {Object} props.navegacion - Navegación del rol (`navegacionDe`)
 * @param {Function} props.onCerrarSesion - Pide confirmar el cierre de sesión
 */
function Sidebar({ navegacion, onCerrarSesion }) {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [logoLoaded, setLogoLoaded] = useState(false);

  return (
    <aside className="w-64 bg-superficie border-r border-borde min-h-screen flex flex-col">
      <button
        type="button"
        className="px-6 py-7 flex flex-col items-center"
        onClick={() => navigate(rutaInicial(user))}
        aria-label="Ir al inicio"
      >
        <div className="h-16 mb-2 flex items-center justify-center">
          <img
            src={logo}
            alt=""
            className={`h-16 w-auto transition-opacity duration-200 ${logoLoaded ? 'opacity-100' : 'opacity-0'}`}
            onLoad={() => setLogoLoaded(true)}
          />
        </div>
        {user?.prestamista && (
          <p className="text-apoyo font-semibold text-texto text-center leading-tight mb-1">{user.prestamista}</p>
        )}
        <p className="text-minimo text-texto-secundario uppercase tracking-wider">{navegacion.subtitulo}</p>
      </button>

      <div className="mx-5 border-t border-borde"></div>

      <nav aria-label="Secciones" className="flex-1 py-4 space-y-0.5">
        {navegacion.principal.map((enlace) => (
          <EnlaceNav key={enlace.to} enlace={enlace} lugar="lateral" />
        ))}
      </nav>

      <div className="mx-5 border-t border-borde"></div>

      <div className="py-3">
        {navegacion.cuenta.map((enlace) => (
          <EnlaceNav key={enlace.to} enlace={enlace} lugar="lateral" />
        ))}
        <button
          type="button"
          onClick={onCerrarSesion}
          className="flex items-center gap-3 px-5 min-h-11 py-3 text-apoyo text-peligro hover:text-peligro-fuerte hover:bg-error-fondo w-full text-left transition-colors border-l-[3px] border-l-transparent"
        >
          <LogOut size={20} aria-hidden="true" />
          <span>Cerrar sesión</span>
        </button>
      </div>

      <div className="px-5 py-4 border-t border-borde bg-fondo">
        <p className="text-minimo text-texto-secundario uppercase tracking-wider">Sesión activa</p>
        <p className="text-apoyo font-medium text-texto truncate mt-0.5">{user?.username}</p>
      </div>
    </aside>
  );
}

export default Sidebar;
