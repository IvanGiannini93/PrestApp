import { CircleCheck, Info, TriangleAlert } from 'lucide-react';
import { CLASES_DE_ESTADO } from '../../theme/clasesDeEstado';

/** Borde e ícono por tipo. Las clases van completas para que Tailwind las encuentre. */
const TIPOS = {
  info: { borde: 'border-info/20', icono: Info },
  exito: { borde: 'border-exito/20', icono: CircleCheck },
  aviso: { borde: 'border-aviso/20', icono: TriangleAlert },
  error: { borde: 'border-error/20', icono: TriangleAlert },
};

/**
 * Mensaje que se queda en la pantalla (los pasajeros van como aviso flotante, ver `useAvisos`).
 * @param {Object} props
 * @param {'info'|'exito'|'aviso'|'error'} props.tipo - Variante visual
 * @param {string} props.className - Clases adicionales (márgenes)
 * @param {React.ReactNode} props.children - Contenido
 */
function Alerta({ tipo = 'error', className = '', children }) {
  const { borde, icono: Icono } = TIPOS[tipo];
  return (
    <div
      role={tipo === 'error' ? 'alert' : 'status'}
      className={`flex items-start gap-2 border px-4 py-3 rounded-campo text-apoyo ${CLASES_DE_ESTADO[tipo]} ${borde} ${className}`}
    >
      <Icono size={18} className="mt-0.5 shrink-0" aria-hidden="true" />
      <div>{children}</div>
    </div>
  );
}

export default Alerta;
