import { Ban } from 'lucide-react';
import Table from '../common/Table';
import MenuAcciones from '../common/MenuAcciones';
import StatusBadge from '../common/StatusBadge';
import { formatCurrency } from '../../utils/formatters';

const COLUMNAS = [
  { key: 'cliente', label: 'Cliente', tarjeta: 'titulo' },
  { key: 'monto', label: 'Monto' },
  { key: 'cuotas', label: 'Cuotas pagadas' },
  { key: 'estado', label: 'Estado', tarjeta: 'esquina' },
];

/**
 * Lista de préstamos: se abre el detalle tocando la fila; cancelar va en el menú de la fila.
 * @param {Object} props
 * @param {Array} props.prestamos - Lista de préstamos (no vacía)
 * @param {Function} props.onSelect - Abre el detalle (recibe el préstamo)
 * @param {Function} props.onCancelar - Pide cancelar (recibe el préstamo)
 */
function PrestamoList({ prestamos, onSelect, onCancelar }) {
  const nombre = (p) => `${p.clienteNombre} ${p.clienteApellido}`;

  const renderCell = (p, key) => {
    switch (key) {
      case 'cliente':
        return nombre(p);
      case 'monto':
        return formatCurrency(p.monto);
      case 'cuotas':
        return `${p.cuotasPagadas} de ${p.totalCuotas}`;
      case 'estado':
        return <StatusBadge status={p.estado} />;
      default:
        return p[key];
    }
  };

  const acciones = (p) => {
    const cancelable = onCancelar && p.estado !== 'COMPLETADO' && p.estado !== 'CANCELADO';
    return (
      <MenuAcciones
        etiqueta={`Más acciones para el préstamo de ${nombre(p)}`}
        opciones={[
          cancelable && { etiqueta: 'Cancelar préstamo', icono: Ban, peligro: true, onClick: () => onCancelar(p) },
        ]}
      />
    );
  };

  return (
    <Table columns={COLUMNAS} data={prestamos} renderCell={renderCell} onRowClick={onSelect} acciones={acciones} />
  );
}

export default PrestamoList;
