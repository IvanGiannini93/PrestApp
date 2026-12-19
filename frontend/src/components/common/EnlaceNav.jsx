import { NavLink } from 'react-router-dom';

const ESTILOS = {
  lateral: {
    base: 'flex items-center gap-3 px-5 min-h-11 py-3 text-apoyo font-medium border-l-[3px] transition-colors',
    activo: 'border-l-marca bg-marca-suave text-marca-fuerte',
    inactivo: 'border-l-transparent text-texto-secundario hover:text-texto hover:bg-fondo-suave',
  },
  inferior: {
    base: 'flex flex-1 flex-col items-center justify-center gap-0.5 min-h-14 text-minimo transition-colors',
    activo: 'text-marca-fuerte',
    inactivo: 'text-texto-secundario hover:text-texto',
  },
  menu: {
    base: 'flex items-center gap-3 px-4 min-h-12 rounded-campo text-cuerpo transition-colors',
    activo: 'bg-marca-suave text-marca-fuerte font-medium',
    inactivo: 'text-texto hover:bg-fondo-suave',
  },
};

/**
 * Enlace de navegación (ver `navegacion.js`) con el estilo de donde se muestra.
 * @param {Object} props
 * @param {{ to: string, label: string, icono: import('lucide-react').LucideIcon }} props.enlace - Destino
 * @param {'lateral'|'inferior'|'menu'} props.lugar - Barra lateral, barra inferior o menú «Más»
 * @param {Function} props.onClick - Al tocarlo (para cerrar el menú)
 */
function EnlaceNav({ enlace, lugar, onClick }) {
  const { base, activo, inactivo } = ESTILOS[lugar];
  const Icono = enlace.icono;
  return (
    <NavLink to={enlace.to} onClick={onClick} className={({ isActive }) => `${base} ${isActive ? activo : inactivo}`}>
      <Icono size={lugar === 'inferior' ? 22 : 20} aria-hidden="true" />
      <span>{enlace.label}</span>
    </NavLink>
  );
}

export default EnlaceNav;
