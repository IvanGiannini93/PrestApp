import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import { getProximasCuotas, getReporteCobranza } from '../../api/reporteApi';
import { formatCurrency, formatDate } from '../../utils/formatters';
import StatusBadge from '../../components/common/StatusBadge';
import { ChartColumn, HandCoins, UserPlus } from 'lucide-react';
import Button from '../../components/common/Button';

/**
 * Dashboard principal del administrador.
 */
function DashboardPage() {
  const { user } = useAuth();
  const [reporte, setReporte] = useState(null);
  const [proximasCuotas, setProximasCuotas] = useState([]);
  const navigate = useNavigate();

  const hoy = new Date();
  const opcionesFecha = { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' };
  const fechaFormateada = hoy.toLocaleDateString('es-AR', opcionesFecha);

  useEffect(() => {
    getReporteCobranza()
      .then((res) => setReporte(res.data.data))
      .catch(() => {});
    getProximasCuotas(5)
      .then((res) => setProximasCuotas(res.data.data))
      .catch(() => {});
  }, []);

  return (
    <div>
      {/* Header con saludo */}
      <div className="bg-gradient-to-r from-primary-700 to-primary-600 rounded-xl p-6 mb-6 text-white">
        <h2 className="text-xl font-bold">Hola, {user?.displayName || user?.username}</h2>
        <p className="text-primary-200 text-sm mt-1 capitalize">{fechaFormateada}</p>
      </div>

      {/* Atajos con estilo outline */}
      <div className="flex flex-wrap justify-center gap-3 mb-6">
        <Button variant="secundario" icono={UserPlus} onClick={() => navigate('/admin/clientes?nuevo=true')}>
          Nuevo Cliente
        </Button>
        <Button variant="secundario" icono={HandCoins} onClick={() => navigate('/admin/prestamos?nuevo=true')}>
          Nuevo Préstamo
        </Button>
        <Button variant="secundario" icono={ChartColumn} onClick={() => navigate('/admin/reportes')}>
          Reportes
        </Button>
      </div>

      {/* Métricas rápidas */}
      {reporte && (
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-6">
          <div className="bg-white rounded-xl border border-gray-100 p-4 shadow-sm">
            <p className="text-xs text-texto-secundario uppercase tracking-wide">Cobrado</p>
            <p className="text-xl font-bold text-green-600 mt-1">{formatCurrency(reporte.montoPagadas)}</p>
            <p className="text-xs text-texto-secundario mt-1">{reporte.cantidadPagadas} cuotas</p>
          </div>
          <div className="bg-white rounded-xl border border-gray-100 p-4 shadow-sm">
            <p className="text-xs text-texto-secundario uppercase tracking-wide">Pendiente</p>
            <p className="text-xl font-bold text-yellow-600 mt-1">{formatCurrency(reporte.montoPendientes)}</p>
            <p className="text-xs text-texto-secundario mt-1">{reporte.cantidadPendientes} cuotas</p>
          </div>
          <div className="bg-white rounded-xl border border-gray-100 p-4 shadow-sm">
            <p className="text-xs text-texto-secundario uppercase tracking-wide">Vencido</p>
            <p className="text-xl font-bold text-red-600 mt-1">{formatCurrency(reporte.montoVencidas)}</p>
            <p className="text-xs text-texto-secundario mt-1">{reporte.cantidadVencidas} cuotas</p>
          </div>
        </div>
      )}

      {/* Próximas cuotas */}
      <div className="bg-white rounded-xl border border-gray-100 shadow-sm">
        <div className="px-6 py-4 border-b border-gray-100">
          <h3 className="text-sm font-semibold text-texto uppercase tracking-wide">Próximas cuotas a cobrar</h3>
        </div>
        {proximasCuotas.length === 0 ? (
          <div className="p-6 text-center text-texto-secundario text-sm">No hay cuotas próximas a vencer</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-gray-100">
              <thead className="bg-gray-50/50">
                <tr>
                  <th className="px-6 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Cliente</th>
                  <th className="px-6 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Cuota</th>
                  <th className="px-6 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Monto</th>
                  <th className="px-6 py-3 text-left text-xs font-medium text-texto-secundario uppercase">
                    Vencimiento
                  </th>
                  <th className="px-6 py-3 text-left text-xs font-medium text-texto-secundario uppercase">Estado</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-50">
                {proximasCuotas.map((cuota) => (
                  <tr key={cuota.cuotaId} className="hover:bg-gray-50/50">
                    <td className="px-6 py-3.5 text-sm font-medium text-texto">{cuota.clienteNombre}</td>
                    <td className="px-6 py-3.5 text-sm text-texto-secundario">
                      #{cuota.numeroCuota} de {cuota.totalCuotas}
                    </td>
                    <td className="px-6 py-3.5 text-sm font-semibold text-texto">{formatCurrency(cuota.monto)}</td>
                    <td className="px-6 py-3.5 text-sm text-texto-secundario">{formatDate(cuota.fechaVencimiento)}</td>
                    <td className="px-6 py-3.5">
                      <StatusBadge status={cuota.estado} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}

export default DashboardPage;
