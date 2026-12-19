import StatusBadge from '../common/StatusBadge';
import Table from '../common/Table';
import { etiquetaMedioPago } from '../../api/pagoApi';
import { formatCurrency, formatDate } from '../../utils/formatters';

const COLUMNAS = [
  { key: 'numeroCuota', label: 'Cuota', tarjeta: 'titulo' },
  { key: 'fechaPago', label: 'Fecha' },
  { key: 'monto', label: 'Monto' },
  { key: 'medioPago', label: 'Medio' },
  { key: 'registradoPor', label: 'Registró' },
  { key: 'estado', label: 'Estado', tarjeta: 'esquina' },
];

/**
 * Historial de pagos de un préstamo, incluidos los anulados con su motivo.
 * @param {Object} props
 * @param {Array} props.pagos - Pagos del préstamo (del más reciente al más antiguo)
 */
function PagoHistorial({ pagos }) {
  if (!pagos || pagos.length === 0) {
    return null;
  }

  const renderCell = (pago, key) => {
    switch (key) {
      case 'numeroCuota':
        return `Cuota ${pago.numeroCuota}`;
      case 'fechaPago':
        return formatDate(pago.fechaPago);
      case 'monto':
        return (
          <span className={pago.anulado ? 'line-through text-texto-secundario' : 'font-medium'}>
            {formatCurrency(pago.monto)}
          </span>
        );
      case 'medioPago':
        return etiquetaMedioPago(pago.medioPago);
      case 'estado':
        return (
          <>
            <StatusBadge status={pago.anulado ? 'ANULADO' : 'VIGENTE'} />
            {pago.anulado && (
              <p
                className="mt-1 text-minimo text-texto-secundario whitespace-normal"
                title={`Anulado por ${pago.anuladoPor}`}
              >
                {pago.motivoAnulacion}
              </p>
            )}
          </>
        );
      default:
        return pago[key];
    }
  };

  return (
    <div className="bg-superficie border border-borde rounded-tarjeta overflow-hidden mt-6">
      <h4 className="px-4 py-3 font-semibold text-texto border-b border-borde">Historial de pagos</h4>
      <Table columns={COLUMNAS} data={pagos} renderCell={renderCell} />
    </div>
  );
}

export default PagoHistorial;
