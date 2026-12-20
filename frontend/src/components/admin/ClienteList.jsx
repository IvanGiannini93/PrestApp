import Table from '../common/Table';
import StatusBadge from '../common/StatusBadge';

const COLUMNAS = [
  { key: 'nombre', label: 'Cliente', tarjeta: 'titulo' },
  { key: 'documento', label: 'Documento' },
  { key: 'telefono', label: 'Teléfono' },
  { key: 'acceso', label: 'Portal' },
];

/**
 * Lista de clientes: nombre con su comercio debajo, documento, teléfono y si ya entró al portal. Se toca la fila para
 * abrir la ficha.
 * @param {Object} props
 * @param {Array} props.clientes - Clientes (no vacía)
 * @param {Function} props.onSelect - Abre la ficha (recibe el cliente)
 */
function ClienteList({ clientes, onSelect }) {
  const renderCell = (c, key) => {
    if (key === 'nombre') {
      return (
        <>
          {c.nombreCompleto || c.razonSocial}
          {c.razonSocial && c.nombreCompleto && (
            <span className="block text-minimo font-normal text-texto-secundario">{c.razonSocial}</span>
          )}
        </>
      );
    }
    if (key === 'acceso') return c.acceso ? <StatusBadge status={c.acceso} /> : '-';
    return c[key] || '-';
  };

  return <Table columns={COLUMNAS} data={clientes} onRowClick={onSelect} renderCell={renderCell} />;
}

export default ClienteList;
