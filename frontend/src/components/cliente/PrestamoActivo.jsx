import { useCallback } from 'react';
import StatusBadge from '../common/StatusBadge';
import Contenido from '../common/Contenido';
import EstadoVacio from '../common/EstadoVacio';
import { useCarga } from '../../hooks/useCarga';
import { getMiPrestamoDetalle } from '../../api/portalApi';
import { CircleCheck } from 'lucide-react';
import CuotasPendientes from './CuotasPendientes';
import { formatCurrency } from '../../utils/formatters';
import Alerta from '../common/Alerta';

/**
 * Cuotas pendientes de un préstamo desplegado: se cargan al desplegarlo.
 * @param {Object} props
 * @param {number} props.prestamoId - Préstamo del cliente
 */
function CuotasDelPrestamo({ prestamoId }) {
  const cargar = useCallback(
    () =>
      getMiPrestamoDetalle(prestamoId).then((res) => (res.data.data.cuotas || []).filter((c) => c.estado !== 'PAGADA')),
    [prestamoId]
  );
  const { datos, cargando, error, recargar } = useCarga(cargar, 'No se pudieron cargar las cuotas');
  return (
    <Contenido
      cargando={cargando}
      error={error}
      onReintentar={recargar}
      vacio={datos?.length === 0}
      estadoVacio={<EstadoVacio icono={CircleCheck} titulo="No tenés cuotas pendientes en este préstamo" />}
    >
      <CuotasPendientes cuotas={datos} />
    </Contenido>
  );
}

/**
 * Vista de los préstamos vigentes (activos o en mora) del cliente con acordeón de cuotas.
 * Al hacer click en un préstamo se despliegan sus cuotas pendientes.
 * @param {Object} props
 * @param {Array} props.prestamos - Lista de préstamos vigentes (no vacía)
 * @param {Function} props.onSelect - Callback al hacer click en un préstamo
 * @param {number|null} props.expandedId - ID del préstamo expandido
 */
function PrestamoActivo({ prestamos, onSelect, expandedId }) {
  const frecuenciaLabels = {
    DIARIA: 'Diaria',
    SEMANAL: 'Semanal',
    QUINCENAL: 'Quincenal',
    MENSUAL: 'Mensual',
  };

  return (
    <div className="space-y-4">
      {prestamos.map((prestamo, index) => {
        const isExpanded = expandedId === prestamo.id;

        return (
          <div key={prestamo.id} className="bg-white rounded-lg shadow overflow-hidden">
            {/* Header del préstamo - clickeable */}
            <div
              onClick={() => onSelect && onSelect(prestamo)}
              className="p-6 cursor-pointer hover:bg-gray-50 transition-colors"
            >
              <div className="flex justify-between items-start">
                <div className="flex items-center gap-2">
                  <span className={`transform transition-transform ${isExpanded ? 'rotate-90' : ''}`}>▶</span>
                  <div>
                    <p className="text-lg font-bold text-texto">Préstamo #{index + 1}</p>
                    <p className="text-sm text-texto-secundario">
                      {frecuenciaLabels[prestamo.frecuencia] || prestamo.frecuencia}
                    </p>
                  </div>
                </div>
                <StatusBadge status={prestamo.estado} />
              </div>

              {prestamo.estado === 'EN_MORA' && (
                <Alerta tipo="error" className="mt-4">
                  Tenés cuotas vencidas sin pagar. Comunicate con tu prestamista para regularizar el préstamo.
                </Alerta>
              )}

              <div className="grid grid-cols-2 gap-4 mt-4">
                <div>
                  <p className="text-xs text-texto-secundario">Monto Total</p>
                  <p className="font-semibold">{formatCurrency(prestamo.monto)}</p>
                </div>
                <div>
                  <p className="text-xs text-texto-secundario">Cuotas Pendientes</p>
                  <p className="font-semibold">
                    {prestamo.cuotasPendientes} de {prestamo.totalCuotas}
                  </p>
                </div>
              </div>

              {/* Barra de progreso */}
              <div className="mt-4">
                <div className="w-full bg-gray-200 rounded-full h-2">
                  <div
                    className="bg-primary-600 h-2 rounded-full transition-all"
                    style={{ width: `${(prestamo.cuotasPagadas / prestamo.totalCuotas) * 100}%` }}
                  ></div>
                </div>
                <p className="text-xs text-texto-secundario mt-1">
                  {prestamo.cuotasPagadas}/{prestamo.totalCuotas} cuotas pagadas
                </p>
              </div>
            </div>

            {/* Cuotas desplegables */}
            {isExpanded && (
              <div className="border-t border-gray-200 bg-gray-50 p-4">
                <h4 className="text-sm font-semibold text-texto mb-3">Cuotas Pendientes</h4>
                <CuotasDelPrestamo prestamoId={prestamo.id} />
              </div>
            )}
          </div>
        );
      })}
    </div>
  );
}

export default PrestamoActivo;
