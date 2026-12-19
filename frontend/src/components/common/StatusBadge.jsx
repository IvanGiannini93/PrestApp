import { CLASES_DE_ESTADO } from '../../theme/clasesDeEstado';

/** Estado → [texto, color de estado]. Pendiente es neutro: vence más adelante y no pide atención. */
const ESTADOS = {
  PAGADA: ['Pagada', 'exito'],
  PENDIENTE: ['Pendiente', 'neutro'],
  EN_MORA: ['En Mora', 'error'],
  ACTIVO: ['Activo', 'info'],
  COMPLETADO: ['Completado', 'exito'],
  CANCELADO: ['Cancelado', 'neutro'],
  CANCELADA: ['Cancelada', 'neutro'],
  SUSPENDIDO: ['Suspendido', 'neutro'],
};

/**
 * Componente de badge de estado con colores semánticos.
 * @param {Object} props
 * @param {string} props.status - Estado a mostrar
 */
function StatusBadge({ status }) {
  const [label, color] = ESTADOS[status] || [status, 'neutro'];

  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-minimo ${CLASES_DE_ESTADO[color]}`}>
      {label}
    </span>
  );
}

export default StatusBadge;
