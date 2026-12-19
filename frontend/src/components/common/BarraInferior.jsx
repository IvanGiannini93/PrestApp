import { useState } from 'react';
import { Link } from 'react-router-dom';
import { CircleUser, LogOut, Menu } from 'lucide-react';
import EnlaceNav from './EnlaceNav';
import Modal from './Modal';

/**
 * Barra de navegación inferior (debajo de 1024 px). Lleva las secciones marcadas con `barra`, la acción `nuevo` en
 * el centro y, al final, «Más» (o «Cuenta» si no quedan secciones afuera) con el resto, la cuenta y el cierre.
 * @param {Object} props
 * @param {Object} props.navegacion - Navegación del rol (`navegacionDe`)
 * @param {Function} props.onCerrarSesion - Pide confirmar el cierre de sesión
 */
function BarraInferior({ navegacion, onCerrarSesion }) {
  const [menuAbierto, setMenuAbierto] = useState(false);
  const enBarra = navegacion.principal.filter((e) => e.barra);
  const enMenu = navegacion.principal.filter((e) => !e.barra);
  const mitad = Math.ceil(enBarra.length / 2);
  const tituloMenu = enMenu.length > 0 ? 'Más' : 'Cuenta';
  const cerrarMenu = () => setMenuAbierto(false);
  const { nuevo } = navegacion;

  return (
    <>
      <nav
        aria-label="Secciones"
        className="lg:hidden fixed bottom-0 inset-x-0 z-40 flex items-stretch bg-superficie border-t border-borde pb-[env(safe-area-inset-bottom)]"
      >
        {enBarra.slice(0, mitad).map((enlace) => (
          <EnlaceNav key={enlace.to} enlace={enlace} lugar="inferior" />
        ))}
        {nuevo && (
          <div className="flex flex-1 items-center justify-center">
            <Link
              to={nuevo.to}
              aria-label={nuevo.label}
              className="flex h-12 w-12 items-center justify-center rounded-full bg-marca text-sobre-marca shadow-baja hover:bg-marca-fuerte"
            >
              <nuevo.icono size={24} aria-hidden="true" />
            </Link>
          </div>
        )}
        {enBarra.slice(mitad).map((enlace) => (
          <EnlaceNav key={enlace.to} enlace={enlace} lugar="inferior" />
        ))}
        <button
          type="button"
          onClick={() => setMenuAbierto(true)}
          aria-haspopup="dialog"
          className="flex flex-1 flex-col items-center justify-center gap-0.5 min-h-14 text-minimo text-texto-secundario hover:text-texto"
        >
          {enMenu.length > 0 ? <Menu size={22} aria-hidden="true" /> : <CircleUser size={22} aria-hidden="true" />}
          <span>{tituloMenu}</span>
        </button>
      </nav>

      <Modal isOpen={menuAbierto} onClose={cerrarMenu} title={tituloMenu} variante="hoja">
        <div className="-mx-2 -my-2 space-y-1">
          {[...enMenu, ...navegacion.cuenta].map((enlace) => (
            <EnlaceNav key={enlace.to} enlace={enlace} lugar="menu" onClick={cerrarMenu} />
          ))}
          <button
            type="button"
            onClick={() => {
              cerrarMenu();
              onCerrarSesion();
            }}
            className="flex w-full items-center gap-3 px-4 min-h-12 rounded-campo text-cuerpo text-peligro hover:bg-error-fondo"
          >
            <LogOut size={20} aria-hidden="true" />
            <span>Cerrar sesión</span>
          </button>
        </div>
      </Modal>
    </>
  );
}

export default BarraInferior;
