import { CLASES_DE_ESTADO } from '../../theme/clasesDeEstado';
import { estadoVisual } from '../../utils/estadoVisual';

/**
 * Badge de estado: texto, color e ícono (no depende solo del color). Ver `utils/estadoVisual.js`.
 * @param {Object} props
 * @param {string} props.status - Estado del backend
 * @param {string} props.fechaVencimiento - `yyyy-MM-dd`, en cuotas: muestra «Vence hoy» o los días de atraso
 */
function StatusBadge({ status, fechaVencimiento }) {
  const { texto, color, icono: Icono } = estadoVisual(status, fechaVencimiento);

  return (
    <span
      className={`inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-minimo whitespace-nowrap ${CLASES_DE_ESTADO[color]}`}
    >
      <Icono size={14} aria-hidden="true" />
      {texto}
    </span>
  );
}

export default StatusBadge;
