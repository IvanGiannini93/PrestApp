/**
 * Componente de modal para confirmaciones y diálogos.
 * @param {Object} props
 * @param {boolean} props.isOpen - Si el modal está visible
 * @param {Function} props.onClose - Callback al cerrar
 * @param {string} props.title - Título del modal
 * @param {React.ReactNode} props.children - Contenido
 */
function Modal({ isOpen, onClose, title, children }) {
  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 overflow-y-auto">
      <div className="flex items-center justify-center min-h-screen px-4">
        <div className="fixed inset-0 bg-texto/40" onClick={onClose}></div>
        <div className="relative bg-superficie rounded-tarjeta shadow-alta max-w-md w-full p-6">
          {title && <h3 className="text-seccion text-texto mb-4">{title}</h3>}
          {children}
        </div>
      </div>
    </div>
  );
}

export default Modal;
