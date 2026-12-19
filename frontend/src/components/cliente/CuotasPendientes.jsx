import { diasHasta, formatCurrency, formatDate } from '../../utils/formatters';

/**
 * Lista de cuotas pendientes del cliente con indicadores visuales.
 * @param {Object} props
 * @param {Array} props.cuotas - Lista de cuotas pendientes
 */
function CuotasPendientes({ cuotas }) {
  if (!cuotas || cuotas.length === 0) {
    return (
      <div className="text-center py-8 bg-white rounded-lg shadow">
        <p className="text-texto-secundario">No tenés cuotas pendientes</p>
      </div>
    );
  }

  // La mora la decide el backend (estado EN_MORA); acá solo se avisa lo que está por vencer.
  const getEstadoVisual = (cuota) => {
    if (cuota.estado === 'EN_MORA') {
      return { bg: 'bg-red-50 border-red-200', text: 'text-red-800', label: 'En mora' };
    }
    const dias = diasHasta(cuota.fechaVencimiento);
    if (dias === 0) {
      return { bg: 'bg-yellow-50 border-yellow-200', text: 'text-yellow-800', label: 'Vence hoy' };
    }
    if (dias > 0 && dias <= 3) {
      return { bg: 'bg-yellow-50 border-yellow-200', text: 'text-yellow-800', label: 'Próxima a vencer' };
    }
    return { bg: 'bg-white border-gray-200', text: 'text-texto', label: 'Pendiente' };
  };

  // Las fechas yyyy-MM-dd se ordenan bien como texto.
  const sortedCuotas = [...cuotas].sort((a, b) => a.fechaVencimiento.localeCompare(b.fechaVencimiento));

  return (
    <div className="space-y-3">
      {sortedCuotas.map((cuota) => {
        const visual = getEstadoVisual(cuota);
        return (
          <div key={cuota.id} className={`border rounded-lg p-4 ${visual.bg}`}>
            <div className="flex justify-between items-center">
              <div>
                <p className={`font-medium ${visual.text}`}>Cuota #{cuota.numeroCuota}</p>
                <p className="text-sm text-texto-secundario">Vence: {formatDate(cuota.fechaVencimiento)}</p>
              </div>
              <div className="text-right">
                <p className={`text-lg font-bold ${visual.text}`}>{formatCurrency(cuota.monto)}</p>
                <span className={`text-xs px-2 py-0.5 rounded-full ${visual.bg} ${visual.text} border`}>
                  {visual.label}
                </span>
              </div>
            </div>
          </div>
        );
      })}
    </div>
  );
}

export default CuotasPendientes;
