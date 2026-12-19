import { useEffect, useId, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { EllipsisVertical } from 'lucide-react';

/**
 * Menú de acciones (⋮) de una fila o una pantalla. Lo secundario va arriba y lo irreversible (`peligro`) al final,
 * separado. Se dibuja fuera de la tabla para que no lo corte el desplazamiento; se cierra con Escape, tocando afuera o
 * eligiendo una opción. Las flechas recorren las opciones.
 * @param {Object} props
 * @param {string} props.etiqueta - Nombre accesible del botón («Más acciones para Ana Suárez»)
 * @param {Array<{etiqueta: string, icono?: import('lucide-react').LucideIcon, onClick: Function, peligro?: boolean}>}
 *   props.opciones - Opciones (las vacías o `false` se ignoran)
 */
function MenuAcciones({ etiqueta, opciones }) {
  const [posicion, setPosicion] = useState(null);
  const boton = useRef(null);
  const menu = useRef(null);
  const idMenu = useId();
  const visibles = opciones.filter(Boolean);
  const comunes = visibles.filter((o) => !o.peligro);
  const peligrosas = visibles.filter((o) => o.peligro);
  const abierto = posicion !== null;

  const cerrar = (devolverFoco = true) => {
    setPosicion(null);
    if (devolverFoco) boton.current?.focus();
  };

  const abrir = () => {
    const r = boton.current.getBoundingClientRect();
    const abajo = window.innerHeight - r.bottom > 220;
    setPosicion({
      right: Math.max(8, window.innerWidth - r.right),
      ...(abajo ? { top: r.bottom + 4 } : { bottom: window.innerHeight - r.top + 4 }),
    });
  };

  useEffect(() => {
    if (!abierto) return undefined;
    menu.current?.querySelector('[role=menuitem]')?.focus();
    const afuera = (e) => {
      if (!menu.current?.contains(e.target) && !boton.current?.contains(e.target)) cerrar(false);
    };
    const alDesplazar = () => cerrar(false);
    document.addEventListener('mousedown', afuera);
    window.addEventListener('scroll', alDesplazar, true);
    window.addEventListener('resize', alDesplazar);
    return () => {
      document.removeEventListener('mousedown', afuera);
      window.removeEventListener('scroll', alDesplazar, true);
      window.removeEventListener('resize', alDesplazar);
    };
  }, [abierto]);

  const alTeclear = (e) => {
    const items = [...menu.current.querySelectorAll('[role=menuitem]')];
    const actual = items.indexOf(document.activeElement);
    if (e.key === 'Escape' || e.key === 'Tab') {
      e.preventDefault();
      e.stopPropagation();
      cerrar();
    } else if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
      e.preventDefault();
      const paso = e.key === 'ArrowDown' ? 1 : -1;
      items[(actual + paso + items.length) % items.length]?.focus();
    }
  };

  if (visibles.length === 0) return null;

  const item = (opcion) => (
    <button
      key={opcion.etiqueta}
      type="button"
      role="menuitem"
      onClick={() => {
        cerrar();
        opcion.onClick();
      }}
      className={`flex w-full items-center gap-3 px-4 min-h-11 text-left text-apoyo focus:outline-none focus-visible:bg-fondo-suave hover:bg-fondo-suave ${
        opcion.peligro ? 'text-peligro' : 'text-texto'
      }`}
    >
      {opcion.icono && <opcion.icono size={18} aria-hidden="true" />}
      {opcion.etiqueta}
    </button>
  );

  return (
    <>
      <button
        ref={boton}
        type="button"
        aria-label={etiqueta}
        aria-haspopup="menu"
        aria-expanded={abierto}
        aria-controls={abierto ? idMenu : undefined}
        onClick={() => (abierto ? cerrar() : abrir())}
        className="inline-flex h-11 w-11 items-center justify-center rounded-campo text-texto-secundario hover:bg-fondo-suave hover:text-texto"
      >
        <EllipsisVertical size={20} aria-hidden="true" />
      </button>
      {abierto &&
        createPortal(
          <div
            ref={menu}
            id={idMenu}
            role="menu"
            aria-label={etiqueta}
            onKeyDown={alTeclear}
            style={posicion}
            className="fixed z-[55] min-w-48 py-1 bg-superficie border border-borde rounded-campo shadow-alta"
          >
            {comunes.map(item)}
            {comunes.length > 0 && peligrosas.length > 0 && <div className="my-1 border-t border-borde" />}
            {peligrosas.map(item)}
          </div>,
          document.body
        )}
    </>
  );
}

export default MenuAcciones;
