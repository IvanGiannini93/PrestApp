import { Eye, X } from 'lucide-react';
import Button from '../common/Button';
import StatusBadge from '../common/StatusBadge';
import { formatCurrency } from '../../utils/formatters';

/**
 * Lista de préstamos con acciones inline.
 * @param {Object} props
 * @param {Array} props.prestamos - Lista de préstamos
 * @param {Function} props.onSelect - Callback al ver detalle
 * @param {Function} props.onCancelar - Callback al cancelar
 */
function PrestamoList({ prestamos, onSelect, onCancelar }) {
  if (!prestamos || prestamos.length === 0) {
    return <div className="text-center py-8 text-texto-secundario">No hay préstamos en esta categoría</div>;
  }

  return (
    <div className="overflow-x-auto">
      <table className="min-w-full divide-y divide-gray-200">
        <thead className="bg-gray-50">
          <tr>
            <th className="px-6 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Cliente</th>
            <th className="px-6 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Monto</th>
            <th className="px-6 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Cuotas</th>
            <th className="px-6 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Estado</th>
            <th className="px-6 py-3 text-center text-xs font-medium text-texto-secundario uppercase">Acciones</th>
          </tr>
        </thead>
        <tbody className="bg-white divide-y divide-gray-200">
          {prestamos.map((prestamo) => {
            const canCancel = prestamo.estado !== 'COMPLETADO' && prestamo.estado !== 'CANCELADO';
            return (
              <tr key={prestamo.id} className="hover:bg-gray-50">
                <td className="px-6 py-4 text-sm font-medium text-texto">
                  {prestamo.clienteNombre} {prestamo.clienteApellido}
                </td>
                <td className="px-6 py-4 text-sm text-texto">{formatCurrency(prestamo.monto)}</td>
                <td className="px-6 py-4 text-sm text-texto-secundario">
                  {prestamo.cuotasPagadas}/{prestamo.totalCuotas}
                </td>
                <td className="px-6 py-4">
                  <StatusBadge status={prestamo.estado} />
                </td>
                <td className="px-6 py-4">
                  <div className="flex justify-center gap-2">
                    <Button variant="secundario" size="sm" icono={Eye} onClick={() => onSelect(prestamo)}>
                      Detalle
                    </Button>

                    {canCancel && onCancelar && (
                      <Button
                        variant="textoPeligro"
                        size="sm"
                        icono={X}
                        onClick={(e) => {
                          e.stopPropagation();
                          onCancelar(prestamo.id);
                        }}
                      >
                        Cancelar
                      </Button>
                    )}
                  </div>
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}

export default PrestamoList;
