import { CLASES_DE_ESTADO } from '../../theme/clasesDeEstado';

const BORDES = { error: 'border-error/20', exito: 'border-exito/20' };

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
      className={`border px-4 py-3 rounded-campo text-apoyo ${CLASES_DE_ESTADO[tipo]} ${BORDES[tipo]} ${className}`}
    >
      {children}
    </div>
  );
}

export default Alerta;
