import { CircleCheck, Clock, TriangleAlert } from 'lucide-react';
import {
  PieChart,
  Pie,
  Cell,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
} from 'recharts';
import { getGananciasMensuales, getReporteCobranza } from '../../api/reporteApi';
import { formatCurrency } from '../../utils/formatters';
import { colores, estados } from '../../theme/tokens';
import { useCarga } from '../../hooks/useCarga';
import Contenido from '../../components/common/Contenido';
import Esqueleto from '../../components/common/Esqueleto';

const cargarReportes = () =>
  Promise.all([getReporteCobranza(), getGananciasMensuales()]).then(([reporte, ganancias]) => ({
    reporte: reporte.data.data,
    ganancias: ganancias.data.data || [],
  }));

const COLORS_DONUT = [estados.exito.texto, estados.aviso.texto, estados.error.texto];

/**
 * Página de reportes con gráficos de cobranza.
 */
function ReportesPage() {
  const { datos, cargando, error, recargar } = useCarga(cargarReportes, 'No se pudieron cargar los reportes');

  // Sin datos (cargando o con error) no se muestra ningún total: ni ceros ni gráficos vacíos.
  if (!datos) {
    return (
      <div>
        <h2 className="text-2xl font-bold text-texto mb-6">Reportes</h2>
        <Contenido
          cargando={cargando}
          error={error}
          onReintentar={recargar}
          esqueleto={<Esqueleto filas={4} alto="h-32" className="grid grid-cols-1 lg:grid-cols-2 gap-6" />}
        />
      </div>
    );
  }
  const { reporte, ganancias } = datos;

  // Datos para el donut
  const donutData = [
    { name: 'Cobrado', value: parseFloat(reporte.montoPagadas) || 0 },
    { name: 'Pendiente', value: parseFloat(reporte.montoPendientes) || 0 },
    { name: 'Vencido', value: parseFloat(reporte.montoVencidas) || 0 },
  ].filter((d) => d.value > 0);

  // Ganancia del mes actual
  const mesActual = ganancias.length > 0 ? ganancias[ganancias.length - 1] : null;
  // Ganancia neta total (suma de todos los meses)
  const gananciaTotalNeta = ganancias.reduce((sum, g) => sum + (parseFloat(g.neto) || 0), 0);

  return (
    <div>
      <h2 className="text-2xl font-bold text-texto mb-6">Reportes</h2>

      {/* Fila 1: Donut + Cards resumen */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 mb-6">
        {/* Donut de cobranza */}
        <div className="bg-white rounded-xl border border-gray-100 shadow-sm p-6">
          <h3 className="text-base font-semibold text-texto mb-4">Distribución de Cobranza</h3>
          {donutData.length === 0 ? (
            <p className="text-texto-secundario text-center py-8">Sin datos</p>
          ) : (
            <div className="flex items-center justify-center">
              <ResponsiveContainer width="100%" height={220}>
                <PieChart>
                  <Pie
                    data={donutData}
                    cx="50%"
                    cy="50%"
                    innerRadius={55}
                    outerRadius={90}
                    paddingAngle={4}
                    dataKey="value"
                    strokeWidth={0}
                  >
                    {donutData.map((entry, index) => (
                      <Cell key={entry.name} fill={COLORS_DONUT[index % COLORS_DONUT.length]} />
                    ))}
                  </Pie>
                  <Tooltip formatter={(value) => formatCurrency(value)} />
                </PieChart>
              </ResponsiveContainer>
            </div>
          )}
          {donutData.length > 0 && (
            <div className="flex justify-center gap-5 mt-3">
              {donutData.map((entry, index) => (
                <div key={entry.name} className="flex items-center gap-2">
                  <div className="w-3 h-3 rounded-full" style={{ backgroundColor: COLORS_DONUT[index] }}></div>
                  <span className="text-xs text-texto-secundario">
                    {entry.name}: {formatCurrency(entry.value)}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Cards resumen */}
        <div className="space-y-3">
          <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-5 border-l-4 border-l-green-500">
            <div className="flex justify-between items-center">
              <div>
                <p className="text-sm text-texto-secundario">Cobrado</p>
                <p className="text-2xl font-bold text-green-600">{formatCurrency(reporte.montoPagadas)}</p>
              </div>
              <div className="w-10 h-10 rounded-full bg-green-50 flex items-center justify-center">
                <CircleCheck size={20} className="text-exito" aria-hidden="true" />
              </div>
            </div>
            <p className="text-xs text-texto-secundario mt-1">{reporte.cantidadPagadas} cuotas cobradas</p>
          </div>
          <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-5 border-l-4 border-l-yellow-500">
            <div className="flex justify-between items-center">
              <div>
                <p className="text-sm text-texto-secundario">Pendiente</p>
                <p className="text-2xl font-bold text-yellow-600">{formatCurrency(reporte.montoPendientes)}</p>
              </div>
              <div className="w-10 h-10 rounded-full bg-yellow-50 flex items-center justify-center">
                <Clock size={20} className="text-aviso" aria-hidden="true" />
              </div>
            </div>
            <p className="text-xs text-texto-secundario mt-1">{reporte.cantidadPendientes} cuotas por cobrar</p>
          </div>
          <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-5 border-l-4 border-l-red-500">
            <div className="flex justify-between items-center">
              <div>
                <p className="text-sm text-texto-secundario">Vencido</p>
                <p className="text-2xl font-bold text-red-600">{formatCurrency(reporte.montoVencidas)}</p>
              </div>
              <div className="w-10 h-10 rounded-full bg-red-50 flex items-center justify-center">
                <TriangleAlert size={20} className="text-error" aria-hidden="true" />
              </div>
            </div>
            <p className="text-xs text-texto-secundario mt-1">{reporte.cantidadVencidas} cuotas vencidas</p>
          </div>
        </div>
      </div>

      {/* Fila 2: Cards de ganancias */}
      <div className="grid grid-cols-2 gap-4 mb-6">
        <div className="bg-gradient-to-br from-primary-600 to-primary-700 rounded-xl p-5 text-white">
          <p className="text-xs uppercase tracking-wide text-primary-200">Ganancia neta del mes</p>
          <p className="text-2xl font-bold mt-1">{mesActual ? formatCurrency(mesActual.neto) : '$0'}</p>
        </div>
        <div className="bg-gradient-to-br from-primary-500 to-primary-600 rounded-xl p-5 text-white">
          <p className="text-xs uppercase tracking-wide text-primary-200">Ganancia neta total</p>
          <p className="text-2xl font-bold mt-1">{formatCurrency(gananciaTotalNeta)}</p>
        </div>
      </div>

      {/* Fila 3: Gráfico de barras */}
      <div className="bg-white rounded-xl border border-gray-100 shadow-sm p-6">
        <h3 className="text-base font-semibold text-texto mb-1">Ingresos mensuales</h3>
        <div className="flex items-center gap-4 mb-5">
          <div className="flex items-center gap-1.5">
            <div className="w-3 h-3 rounded-full bg-texto-secundario"></div>
            <span className="text-sm text-texto">Ingreso bruto</span>
          </div>
          <div className="flex items-center gap-1.5">
            <div className="w-3 h-3 rounded-full bg-marca"></div>
            <span className="text-sm text-texto">Ingreso neto</span>
          </div>
        </div>

        {ganancias.every((g) => parseFloat(g.bruto) === 0) ? (
          <p className="text-texto-secundario text-center py-12">Todavía no hay cobros registrados</p>
        ) : (
          <ResponsiveContainer width="100%" height={250}>
            <BarChart data={ganancias} barCategoryGap="25%">
              <CartesianGrid strokeDasharray="3 3" stroke={colores['fondo-suave']} vertical={false} />
              <XAxis
                dataKey="mes"
                tick={{ fontSize: 14, fill: colores.texto }}
                axisLine={{ stroke: colores.borde }}
                tickLine={false}
              />
              <YAxis
                tick={{ fontSize: 13, fill: colores['texto-secundario'] }}
                axisLine={false}
                tickLine={false}
                tickFormatter={(v) => (v > 0 ? `$${(v / 1000).toFixed(0)}k` : '$0')}
              />
              <Tooltip
                formatter={(value, name) => [
                  formatCurrency(value),
                  name === 'bruto' ? 'Ingreso bruto' : 'Ingreso neto',
                ]}
                contentStyle={{
                  borderRadius: '8px',
                  border: `1px solid ${colores.borde}`,
                  fontSize: '14px',
                  color: colores.texto,
                }}
                labelStyle={{ color: colores.texto, fontWeight: 600 }}
                itemStyle={{ color: colores.texto }}
              />
              <Bar dataKey="bruto" fill={colores['texto-secundario']} radius={[4, 4, 0, 0]} maxBarSize={40} />
              <Bar dataKey="neto" fill={colores.marca} radius={[4, 4, 0, 0]} maxBarSize={40} />
            </BarChart>
          </ResponsiveContainer>
        )}
      </div>
    </div>
  );
}

export default ReportesPage;
