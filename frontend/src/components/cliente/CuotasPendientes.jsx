import { formatCurrency, formatDate } from '../../utils/formatters';
import { estadoVisual } from '../../utils/estadoVisual';
import StatusBadge from '../common/StatusBadge';

/** Borde de la tarjeta según el color del estado: las que piden atención se destacan. */
const BORDES = { error: 'border-l-4 border-l-error', aviso: 'border-l-4 border-l-aviso' };

/**
 * Lista de cuotas pendientes del cliente con indicadores visuales.
 * @param {Object} props
 * @param {Array} props.cuotas - Lista de cuotas pendientes (no vacía)
 */
function CuotasPendientes({ cuotas }) {
  // Las fechas yyyy-MM-dd se ordenan bien como texto.
  const sortedCuotas = [...cuotas].sort((a, b) => a.fechaVencimiento.localeCompare(b.fechaVencimiento));

  return (
    <div className="space-y-3">
      {sortedCuotas.map((cuota) => {
        const { color } = estadoVisual(cuota.estado, cuota.fechaVencimiento);
        return (
          <div
            key={cuota.id}
            className={`bg-superficie border border-borde rounded-tarjeta p-4 ${BORDES[color] || ''}`}
          >
            <div className="flex justify-between items-center">
              <div>
                <p className="font-medium text-texto">Cuota #{cuota.numeroCuota}</p>
                <p className="text-sm text-texto-secundario">Vence: {formatDate(cuota.fechaVencimiento)}</p>
              </div>
              <div className="text-right">
                <p className="text-lg font-bold text-texto">{formatCurrency(cuota.monto)}</p>
                <StatusBadge status={cuota.estado} fechaVencimiento={cuota.fechaVencimiento} />
              </div>
            </div>
          </div>
        );
      })}
    </div>
  );
}

export default CuotasPendientes;
