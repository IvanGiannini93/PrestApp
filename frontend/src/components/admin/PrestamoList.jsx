import Table from '../common/Table';
import StatusBadge from '../common/StatusBadge';
import { formatCurrency, formatDate, nombreDelCliente } from '../../utils/formatters';

const COLUMNAS = [
  { key: 'cliente', label: 'Cliente', tarjeta: 'titulo' },
  { key: 'saldo', label: 'Debe' },
  { key: 'avance', label: 'Pagó' },
  { key: 'proxima', label: 'Próxima cuota' },
  { key: 'estado', label: 'Estado', tarjeta: 'esquina' },
];

/**
 * Lista de préstamos: cliente, saldo, avance, próxima cuota (vencimiento y monto) y estado. Se toca la fila entera para abrir el detalle, donde están las
 * acciones (cobrar, cancelar).
 * @param {Object} props
 * @param {Array} props.prestamos - Lista de préstamos (no vacía)
 * @param {Function} props.onSelect - Abre el detalle (recibe el préstamo)
 */
function PrestamoList({ prestamos, onSelect }) {
  const renderCell = (p, key) => {
    switch (key) {
      case 'cliente':
        return nombreDelCliente(p);
      case 'saldo':
        return <span className="font-medium">{formatCurrency(p.saldoRestante)}</span>;
      case 'avance':
        return `${p.cuotasPagadas} de ${p.totalCuotas}`;
      case 'proxima':
        return p.proximaCuotaFecha ? (
          <span>
            {formatDate(p.proximaCuotaFecha)}
            <span className="text-texto-secundario"> · {formatCurrency(p.proximaCuotaMonto)}</span>
          </span>
        ) : (
          <span className="text-texto-secundario">Sin cuotas por cobrar</span>
        );
      case 'estado':
        return <StatusBadge status={p.estado} />;
      default:
        return p[key];
    }
  };

  return <Table columns={COLUMNAS} data={prestamos} renderCell={renderCell} onRowClick={onSelect} />;
}

export default PrestamoList;
