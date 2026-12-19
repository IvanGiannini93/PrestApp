import StatusBadge from '../common/StatusBadge';
import { etiquetaMedioPago } from '../../api/pagoApi';
import { formatCurrency, formatDate } from '../../utils/formatters';

/**
 * Historial de pagos de un préstamo, incluidos los anulados con su motivo.
 * @param {Object} props
 * @param {Array} props.pagos - Pagos del préstamo (del más reciente al más antiguo)
 */
function PagoHistorial({ pagos }) {
  if (!pagos || pagos.length === 0) {
    return null;
  }

  return (
    <div className="bg-white rounded-lg shadow overflow-hidden mt-6">
      <h4 className="px-4 py-3 font-semibold text-texto border-b">Historial de pagos</h4>
      <table className="min-w-full divide-y divide-gray-200">
        <thead className="bg-gray-50">
          <tr>
            <th className="px-4 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Cuota</th>
            <th className="px-4 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Fecha</th>
            <th className="px-4 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Monto</th>
            <th className="px-4 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Medio</th>
            <th className="px-4 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Registró</th>
            <th className="px-4 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Estado</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-gray-200">
          {pagos.map((pago) => (
            <tr key={pago.id} className={pago.anulado ? 'text-texto-secundario' : ''}>
              <td className="px-4 py-3 text-sm">#{pago.numeroCuota}</td>
              <td className="px-4 py-3 text-sm">{formatDate(pago.fechaPago)}</td>
              <td className={`px-4 py-3 text-sm ${pago.anulado ? 'line-through' : 'font-medium'}`}>
                {formatCurrency(pago.monto)}
              </td>
              <td className="px-4 py-3 text-sm">{etiquetaMedioPago(pago.medioPago)}</td>
              <td className="px-4 py-3 text-sm">{pago.registradoPor}</td>
              <td className="px-4 py-3 text-sm">
                <StatusBadge status={pago.anulado ? 'ANULADO' : 'VIGENTE'} />
                {pago.anulado && (
                  <p className="mt-1 text-minimo" title={`Anulado por ${pago.anuladoPor}`}>
                    {pago.motivoAnulacion}
                  </p>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export default PagoHistorial;
