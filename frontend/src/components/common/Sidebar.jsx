import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import EnlaceNav from './EnlaceNav';
import logo from '../../resources/logos/logo.png';
import { rutaInicial } from '../../utils/session';
import MarcaPrestamista, { ConTecnologiaDePrestApp } from './MarcaPrestamista';
import { useMarca } from '../../hooks/useMarca';

/**
 * Barra lateral (desde 1024 px): marca, secciones y la cuenta.
 * @param {Object} props
 * @param {Object} props.navegacion - Navegación del rol (`navegacionDe`)
 */
function Sidebar({ navegacion }) {
  const { user } = useAuth();
  const { marca } = useMarca();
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
        {marca ? (
          <div className="mb-2">
            <MarcaPrestamista nombre={marca.nombre} logo={marca.logo} tamano="grande" apilada />
          </div>
        ) : (
          <div className="h-16 mb-2 flex items-center justify-center">
            <img
              src={logo}
              alt="PrestApp"
              className={`h-16 w-auto transition-opacity duration-200 ${logoLoaded ? 'opacity-100' : 'opacity-0'}`}
              onLoad={() => setLogoLoaded(true)}
            />
          </div>
        )}
        <p className="text-minimo text-texto-secundario">{navegacion.subtitulo}</p>
      </button>

      <div className="mx-5 border-t border-borde"></div>

      <nav aria-label="Secciones" className="flex-1 py-4 space-y-0.5">
        {navegacion.principal.map((enlace) => (
          <EnlaceNav key={enlace.to} enlace={enlace} lugar="lateral" />
        ))}
      </nav>

      <div className="mx-5 border-t border-borde"></div>

      <div className="py-3">
        <EnlaceNav enlace={navegacion.cuenta} lugar="lateral" />
      </div>

      <div className="px-5 py-4 border-t border-borde bg-fondo">
        <p className="text-minimo text-texto-secundario">Sesión activa</p>
        <p className="text-apoyo font-medium text-texto truncate mt-0.5">{user?.username}</p>
        {marca && <ConTecnologiaDePrestApp className="mt-3" />}
      </div>
    </aside>
  );
}

export default Sidebar;
