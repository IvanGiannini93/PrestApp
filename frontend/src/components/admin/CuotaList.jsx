import { Undo2 } from 'lucide-react';
import StatusBadge from '../common/StatusBadge';
import Button from '../common/Button';
import Table from '../common/Table';
import MenuAcciones from '../common/MenuAcciones';
import { formatCurrency, formatDate } from '../../utils/formatters';
import { etiquetaMedioPago } from '../../api/pagoApi';

const COLUMNAS = [
  { key: 'numeroCuota', label: 'Cuota', tarjeta: 'titulo' },
  { key: 'monto', label: 'Monto' },
  { key: 'fechaVencimiento', label: 'Vencimiento' },
  { key: 'pago', label: 'Pago' },
  { key: 'estado', label: 'Estado', tarjeta: 'esquina' },
];

/**
 * Cuotas de un préstamo: «Pagar» siempre a la vista en las que se deben; anular un pago va en el menú de la fila.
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

  const ordenadas = [...cuotas].sort((a, b) => a.numeroCuota - b.numeroCuota);

  const renderCell = (cuota, key) => {
    switch (key) {
      case 'numeroCuota':
        return `Cuota ${cuota.numeroCuota}`;
      case 'monto':
        return <span className="font-medium">{formatCurrency(cuota.monto)}</span>;
      case 'fechaVencimiento':
        return formatDate(cuota.fechaVencimiento);
      case 'pago':
        if (!cuota.fechaPago) return '-';
        return (
          <>
            {formatDate(cuota.fechaPago)}
            {pagosVigentes[cuota.id] && (
              <span className="block text-minimo text-texto-secundario">
                {etiquetaMedioPago(pagosVigentes[cuota.id].medioPago)}
              </span>
            )}
          </>
        );
      case 'estado':
        return <StatusBadge status={cuota.estado} fechaVencimiento={cuota.fechaVencimiento} />;
      default:
        return cuota[key];
    }
  };

  const acciones = (cuota) => {
    if ((cuota.estado === 'PENDIENTE' || cuota.estado === 'EN_MORA') && onPagar) {
      return (
        <Button size="sm" onClick={() => onPagar(cuota)}>
          Pagar
        </Button>
      );
    }
    const pago = pagosVigentes[cuota.id];
    if (cuota.estado === 'PAGADA' && pago && onAnular) {
      return (
        <MenuAcciones
          etiqueta={`Más acciones para la cuota ${cuota.numeroCuota}`}
          opciones={[{ etiqueta: 'Anular pago', icono: Undo2, peligro: true, onClick: () => onAnular(pago) }]}
        />
      );
    }
    return null;
  };

  return (
    <div className="bg-superficie border border-borde rounded-tarjeta overflow-hidden">
      <Table columns={COLUMNAS} data={ordenadas} renderCell={renderCell} acciones={acciones} />
    </div>
  );
}

export default CuotaList;
