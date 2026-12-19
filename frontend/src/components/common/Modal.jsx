import { useEffect, useId, useRef } from 'react';
import { createPortal } from 'react-dom';
import { X } from 'lucide-react';
import Button from './Button';

const ENFOCABLES =
  'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';

/**
 * `formulario` ocupa toda la pantalla en celular; `confirmacion` queda como tarjeta; `hoja` sube desde abajo en
 * celular (menús) y es una tarjeta desde 640 px.
 */
const PANELES = {
  confirmacion: 'max-w-md mx-4 rounded-tarjeta max-h-[90vh]',
  formulario: 'h-full sm:h-auto sm:max-w-lg sm:mx-4 sm:rounded-tarjeta sm:max-h-[90vh]',
  hoja: 'self-end sm:self-center sm:max-w-md sm:mx-4 rounded-t-tarjeta sm:rounded-tarjeta max-h-[85vh]',
};

/**
 * Diálogo modal único: `role="dialog"`, foco atrapado adentro (vuelve al elemento que lo abrió al cerrar),
 * Escape y la X cierran, y el fondo no se desplaza. Los botones van en `<AccionesModal>`, fijos abajo.
 * @param {Object} props
 * @param {boolean} props.isOpen - Si el modal está visible
 * @param {Function} props.onClose - Callback al cerrar (Escape, X o clic afuera)
 * @param {string} props.title - Título del modal (nombre accesible del diálogo)
 * @param {'confirmacion'|'formulario'|'hoja'} props.variante - Tamaño y comportamiento en celular
 * @param {React.ReactNode} props.children - Contenido
 */
function Modal({ isOpen, onClose, title, variante = 'confirmacion', children }) {
  const idTitulo = useId();
  const panel = useRef(null);
  const cerrar = useRef(onClose);

  useEffect(() => {
    cerrar.current = onClose;
  });

  useEffect(() => {
    if (!isOpen) return undefined;
    const previo = document.activeElement;
    const desborde = document.body.style.overflow;
    document.body.style.overflow = 'hidden';

    // Foco inicial: el primer campo si es un formulario; si no, el diálogo (el lector anuncia el título).
    (panel.current.querySelector('input:not([disabled]), select, textarea') || panel.current).focus();

    const alTeclear = (e) => {
      if (e.key === 'Escape') {
        e.stopPropagation();
        cerrar.current();
        return;
      }
      if (e.key !== 'Tab') return;
      const lista = [...panel.current.querySelectorAll(ENFOCABLES)];
      if (lista.length === 0) {
        e.preventDefault();
        return;
      }
      const primero = lista[0];
      const ultimo = lista[lista.length - 1];
      const actual = document.activeElement;
      if (e.shiftKey && (actual === primero || actual === panel.current)) {
        e.preventDefault();
        ultimo.focus();
      } else if (!e.shiftKey && (actual === ultimo || !panel.current.contains(actual))) {
        e.preventDefault();
        primero.focus();
      }
    };
    document.addEventListener('keydown', alTeclear);
    return () => {
      document.removeEventListener('keydown', alTeclear);
      document.body.style.overflow = desborde;
      previo?.focus?.();
    };
  }, [isOpen]);

  if (!isOpen) return null;

  return createPortal(
    <div className="fixed inset-0 z-50 flex items-center justify-center">
      <div className="fixed inset-0 bg-texto/40" onClick={onClose} aria-hidden="true"></div>
      <div
        ref={panel}
        role="dialog"
        aria-modal="true"
        aria-labelledby={title ? idTitulo : undefined}
        tabIndex={-1}
        className={`relative w-full flex flex-col bg-superficie shadow-alta focus:outline-none ${PANELES[variante]}`}
      >
        <div className="flex items-center justify-between gap-2 pl-6 pr-2 py-2 border-b border-borde">
          <h2 id={idTitulo} className="text-seccion text-texto">
            {title}
          </h2>
          <Button variant="texto" size="sm" icono={X} onClick={onClose} aria-label="Cerrar" className="text-texto" />
        </div>
        <div className="flex-1 overflow-y-auto p-6">{children}</div>
      </div>
    </div>,
    document.body
  );
}

/**
 * Botones de un modal, fijos al pie mientras se desplaza el contenido. En celular ocupan todo el ancho, con la
 * acción principal (la última) arriba.
 * @param {Object} props
 * @param {React.ReactNode} props.children - Botones, de menor a mayor importancia
 */
export function AccionesModal({ children }) {
  return (
    <div className="sticky bottom-0 -mx-6 -mb-6 mt-6 px-6 py-4 bg-superficie border-t border-borde flex flex-col-reverse sm:flex-row sm:justify-end gap-3 [&>*]:w-full sm:[&>*]:w-auto">
      {children}
    </div>
  );
}

export default Modal;
