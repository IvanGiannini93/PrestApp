/**
 * Celda: la de la columna `renderCell` si hay, o el valor tal cual.
 * @param {Function} renderCell - Render personalizado
 * @param {Object} fila - Fila
 * @param {string} key - Columna
 * @param {number} indice - Posición de la fila
 * @returns {React.ReactNode}
 */
const celda = (renderCell, fila, key, indice) => (renderCell ? renderCell(fila, key, indice) : fila[key]);

/**
 * Props para que una fila o tarjeta se abra con un toque y con el teclado (Enter o Espacio).
 * @param {Function} onRowClick - Qué hacer al abrirla (sin él, la fila no es interactiva)
 * @param {Object} fila - Fila
 * @returns {Object} Props del elemento
 */
const abrible = (onRowClick, fila) =>
  onRowClick
    ? {
        tabIndex: 0,
        onClick: () => onRowClick(fila),
        onKeyDown: (e) => {
          if (e.target !== e.currentTarget || (e.key !== 'Enter' && e.key !== ' ')) return;
          e.preventDefault();
          onRowClick(fila);
        },
      }
    : {};

/** Las acciones de una fila no la abren. */
const sinAbrir = (e) => e.stopPropagation();

/**
 * Ancho del contenedor desde el que se muestra la tabla (debajo, tarjetas). Se mide el lugar que tiene la tabla, no la
 * ventana: en una página angosta o con el menú abierto no aparece cortada ni con desplazamiento horizontal. Tailwind
 * necesita las clases enteras en el código: cambiar el ancho en las dos.
 */
const COMO_TARJETAS = '[@container(min-width:46rem)]:hidden';
const COMO_TABLA = 'hidden [@container(min-width:46rem)]:block';

/**
 * Tabla cuando su contenedor mide 46rem (736 px) o más y tarjetas debajo, con los mismos datos. Las filas (y las tarjetas) se abren tocándolas enteras
 * o con el teclado. Lo que se hace con una fila va en `acciones`: lo principal a la vista y lo secundario e
 * irreversible en un `MenuAcciones`.
 * @param {Object} props
 * @param {Array<{key: string, label: string, tarjeta?: 'titulo'|'esquina'|'oculta'}>} props.columns - Columnas. En la
 *   tarjeta, `titulo` va arriba (por defecto, la primera), `esquina` arriba a la derecha (un estado) y `oculta` no va
 * @param {Array<Object>} props.data - Filas (con `id`)
 * @param {Function} props.onRowClick - Al abrir una fila (opcional)
 * @param {Function} props.renderCell - Render de una celda: `(fila, key, indice)` (opcional)
 * @param {Function} props.acciones - Acciones de una fila: `(fila) => ReactNode` (opcional)
 */
function Table({ columns, data, onRowClick, renderCell, acciones }) {
  if (!data || data.length === 0) {
    return <div className="text-center py-8 text-texto-secundario">No hay datos disponibles</div>;
  }

  const titulo = columns.find((c) => c.tarjeta === 'titulo') || columns[0];
  const esquina = columns.find((c) => c.tarjeta === 'esquina');
  const datos = columns.filter((c) => c !== titulo && c !== esquina && c.tarjeta !== 'oculta');
  const interactiva = onRowClick ? 'cursor-pointer hover:bg-fondo-suave focus-visible:bg-fondo-suave' : '';

  return (
    <div className="[container-type:inline-size]">
      <ul className={`${COMO_TARJETAS} divide-y divide-borde`}>
        {data.map((fila, indice) => (
          <li key={fila.id ?? indice} {...abrible(onRowClick, fila)} className={`p-4 space-y-3 ${interactiva}`}>
            <div className="flex items-start justify-between gap-3">
              <div className="min-w-0 font-medium text-texto">{celda(renderCell, fila, titulo.key, indice)}</div>
              {esquina && <div className="shrink-0">{celda(renderCell, fila, esquina.key, indice)}</div>}
            </div>
            {datos.length > 0 && (
              <dl className="grid grid-cols-2 gap-x-4 gap-y-2 text-apoyo">
                {datos.map((col) => (
                  <div key={col.key} className="min-w-0">
                    <dt className="text-minimo text-texto-secundario">{col.label}</dt>
                    <dd className="text-texto break-words">{celda(renderCell, fila, col.key, indice)}</dd>
                  </div>
                ))}
              </dl>
            )}
            {acciones && (
              <div className="flex flex-wrap items-center justify-end gap-2" onClick={sinAbrir} onKeyDown={sinAbrir}>
                {acciones(fila)}
              </div>
            )}
          </li>
        ))}
      </ul>

      <div className={`${COMO_TABLA} overflow-x-auto`}>
        <table className="min-w-full divide-y divide-borde">
          <thead className="bg-fondo-suave">
            <tr>
              {columns.map((col) => (
                <th
                  key={col.key}
                  scope="col"
                  className="px-4 py-3 text-left text-minimo text-texto-secundario uppercase tracking-wider"
                >
                  {col.label}
                </th>
              ))}
              {acciones && (
                <th scope="col" className="px-4 py-3">
                  <span className="sr-only">Acciones</span>
                </th>
              )}
            </tr>
          </thead>
          <tbody className="bg-superficie divide-y divide-borde">
            {data.map((fila, indice) => (
              <tr key={fila.id ?? indice} {...abrible(onRowClick, fila)} className={interactiva}>
                {columns.map((col) => (
                  <td key={col.key} className="px-4 py-3 whitespace-nowrap text-apoyo text-texto">
                    {celda(renderCell, fila, col.key, indice)}
                  </td>
                ))}
                {acciones && (
                  <td className="px-4 py-2 whitespace-nowrap w-px">
                    <div className="flex items-center justify-end gap-2" onClick={sinAbrir} onKeyDown={sinAbrir}>
                      {acciones(fila)}
                    </div>
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export default Table;
