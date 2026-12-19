import StatusBadge from '../common/StatusBadge';
import Button from '../common/Button';
import { formatCurrency, formatDate } from '../../utils/formatters';
import { etiquetaMedioPago } from '../../api/pagoApi';

/**
 * Lista de cuotas con botón de pago.
 * @param {Object} props
 * @param {Array} props.cuotas - Lista de cuotas
 * @param {Function} props.onPagar - Callback al pagar (recibe la cuota)
 * @param {Object} [props.pagosVigentes] - Pago vigente de cada cuota pagada, por ID de cuota
 * @param {Function} [props.onAnular] - Callback para anular un pago (recibe el pago)
 */
function CuotaList({ cuotas, onPagar, pagosVigentes = {}, onAnular }) {
  if (!cuotas || cuotas.length === 0) {
    return <p className="text-texto-secundario text-center py-4">No hay cuotas</p>;
  }

  return (
    <div className="bg-white rounded-lg shadow overflow-x-auto">
      <table className="min-w-full divide-y divide-gray-200">
        <thead className="bg-gray-50">
          <tr>
            <th className="px-4 py-3 text-left text-xs font-medium text-texto-secundario uppercase">#</th>
            <th className="px-4 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Monto</th>
            <th className="px-4 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Vencimiento</th>
            <th className="px-4 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Pago</th>
            <th className="px-4 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Estado</th>
            <th className="px-4 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Acción</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-gray-200">
          {[...cuotas]
            .sort((a, b) => a.numeroCuota - b.numeroCuota)
            .map((cuota) => (
              <tr key={cuota.id}>
                <td className="px-4 py-3 text-sm">{cuota.numeroCuota}</td>
                <td className="px-4 py-3 text-sm font-medium">{formatCurrency(cuota.monto)}</td>
                <td className="px-4 py-3 text-sm">{formatDate(cuota.fechaVencimiento)}</td>
                <td className="px-4 py-3 text-sm">
                  {cuota.fechaPago ? formatDate(cuota.fechaPago) : '-'}
                  {pagosVigentes[cuota.id] && (
                    <span className="block text-xs text-texto-secundario">
                      {etiquetaMedioPago(pagosVigentes[cuota.id].medioPago)}
                    </span>
                  )}
                </td>
                <td className="px-4 py-3">
                  <StatusBadge status={cuota.estado} fechaVencimiento={cuota.fechaVencimiento} />
                </td>
                <td className="px-4 py-3">
                  {(cuota.estado === 'PENDIENTE' || cuota.estado === 'EN_MORA') && onPagar && (
                    <Button variant="principal" onClick={() => onPagar(cuota)} className="text-xs px-2 py-1">
                      Pagar
                    </Button>
                  )}
                  {cuota.estado === 'PAGADA' && pagosVigentes[cuota.id] && onAnular && (
                    <Button
                      variant="secundario"
                      onClick={() => onAnular(pagosVigentes[cuota.id])}
                      className="text-xs px-2 py-1"
                    >
                      Anular
                    </Button>
                  )}
                </td>
              </tr>
            ))}
        </tbody>
      </table>
    </div>
  );
}

export default CuotaList;
