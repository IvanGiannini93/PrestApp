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
 * Cuotas de un préstamo: «Cobrar» destacado en la que toca cobrar (la impaga más vieja) y discreto en las demás
 * impagas; anular un pago va en el menú de la fila.
 * @param {Object} props
 * @param {Array} props.cuotas - Lista de cuotas
 * @param {Function} props.onPagar - Abre el cobro (recibe la cuota); sin él no se muestra «Cobrar»
 * @param {Object} [props.pagosVigentes] - Pago vigente de cada cuota pagada, por ID de cuota
 * @param {Function} [props.onAnular] - Callback para anular un pago (recibe el pago)
 */
function CuotaList({ cuotas, onPagar, pagosVigentes = {}, onAnular }) {
  if (!cuotas || cuotas.length === 0) {
    return <p className="text-texto-secundario text-center py-4">No hay cuotas</p>;
  }

  const ordenadas = [...cuotas].sort((a, b) => a.numeroCuota - b.numeroCuota);
  const impaga = (c) => c.estado === 'PENDIENTE' || c.estado === 'EN_MORA';
  const queToca = ordenadas.find(impaga);

  const renderCell = (cuota, key) => {
    switch (key) {
      case 'numeroCuota':
        return `Cuota ${cuota.numeroCuota}`;
      case 'monto':
        // A medio pagar: lo que falta, y cuánto pagó de cuánto.
        return Number(cuota.montoPagado) > 0 && impaga(cuota) ? (
          <span>
            <span className="font-medium">{formatCurrency(cuota.saldo)}</span>
            <span className="block text-minimo text-texto-secundario">
              Pagó {formatCurrency(cuota.montoPagado)} de {formatCurrency(cuota.monto)}
            </span>
          </span>
        ) : (
          <span className="font-medium">{formatCurrency(cuota.monto)}</span>
        );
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
    if (impaga(cuota) && onPagar) {
      return (
        <Button
          size="sm"
          variant={cuota === queToca ? 'principal' : 'secundario'}
          onClick={() => onPagar(cuota)}
          aria-label={`Cobrar cuota ${cuota.numeroCuota}`}
        >
          Cobrar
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
