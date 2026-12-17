const ESTILOS = {
  error: 'bg-red-50 border-red-200 text-red-700',
  exito: 'bg-green-50 border-green-200 text-green-700',
};

/**
 * Mensaje de error o de éxito en un recuadro de color.
 * @param {Object} props
 * @param {'error'|'exito'} props.tipo - Variante visual
 * @param {string} props.className - Clases adicionales (márgenes)
 * @param {React.ReactNode} props.children - Contenido
 */
function Alerta({ tipo = 'error', className = '', children }) {
  return (
    <div
      role={tipo === 'error' ? 'alert' : 'status'}
      className={`border px-4 py-3 rounded-lg text-sm ${ESTILOS[tipo]} ${className}`}
    >
      {children}
    </div>
  );
}

export default Alerta;
