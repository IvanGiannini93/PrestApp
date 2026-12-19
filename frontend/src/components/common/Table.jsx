/**
 * Componente de tabla genérica reutilizable.
 * @param {Object} props
 * @param {Array<{key: string, label: string}>} props.columns - Definición de columnas
 * @param {Array<Object>} props.data - Datos a mostrar
 * @param {Function} props.onRowClick - Callback al hacer click en una fila
 * @param {Function} props.renderCell - Función custom para renderizar celdas
 */
function Table({ columns, data, onRowClick, renderCell }) {
  if (!data || data.length === 0) {
    return <div className="text-center py-8 text-texto-secundario">No hay datos disponibles</div>;
  }

  return (
    <div className="overflow-x-auto">
      <table className="min-w-full divide-y divide-borde">
        <thead className="bg-fondo-suave">
          <tr>
            {columns.map((col) => (
              <th
                key={col.key}
                className="px-6 py-3 text-left text-minimo text-texto-secundario uppercase tracking-wider"
              >
                {col.label}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="bg-superficie divide-y divide-borde">
          {data.map((row, index) => (
            <tr
              key={row.id || index}
              onClick={() => onRowClick && onRowClick(row)}
              className={onRowClick ? 'cursor-pointer hover:bg-fondo-suave' : ''}
            >
              {columns.map((col) => (
                <td key={col.key} className="px-6 py-4 whitespace-nowrap text-apoyo text-texto">
                  {renderCell ? renderCell(row, col.key, index) : row[col.key]}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export default Table;
