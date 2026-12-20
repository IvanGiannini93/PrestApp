import { BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';
import { getGananciasMensuales, getReporteCobranza } from '../../api/reporteApi';
import { formatCurrency } from '../../utils/formatters';
import { colores, series } from '../../theme/tokens';
import { useCarga } from '../../hooks/useCarga';
import Contenido from '../../components/common/Contenido';
import Esqueleto from '../../components/common/Esqueleto';

/** Meses que devuelve el backend (`/reportes/ganancias-mensuales`), del más viejo al actual. */
const MESES = 6;

/** Nombre completo de los meses abreviados que manda el backend («Dic» → «diciembre»). */
const NOMBRE_DEL_MES = {
  Ene: 'enero',
  Feb: 'febrero',
  Mar: 'marzo',
  Abr: 'abril',
  May: 'mayo',
  Jun: 'junio',
  Jul: 'julio',
  Ago: 'agosto',
  Sep: 'septiembre',
  Oct: 'octubre',
  Nov: 'noviembre',
  Dic: 'diciembre',
};

const cargarReportes = () =>
  Promise.all([getReporteCobranza(), getGananciasMensuales()]).then(([reporte, ganancias]) => ({
    reporte: reporte.data.data,
    ganancias: (ganancias.data.data || []).map((g) => {
      const bruto = Number(g.bruto) || 0;
      const ganancia = Number(g.neto) || 0;
      return { mes: g.mes, cobrado: bruto, ganancia, capital: Math.max(bruto - ganancia, 0) };
    }),
  }));

/**
 * Punto de color de una leyenda.
 * @param {Object} props
 * @param {string} props.color - Color de la serie
 */
const Punto = ({ color }) => (
  <span className="inline-block h-3 w-3 shrink-0 rounded-sm" style={{ backgroundColor: color }} aria-hidden="true" />
);

/**
 * Tooltip de un mes: cobrado y cómo se compone.
 * @param {Object} props - Props de Recharts
 */
function DetalleDelMes({ active, payload, label }) {
  if (!active || !payload?.length) return null;
  const mes = payload[0].payload;
  return (
    <div className="rounded-campo border border-borde bg-superficie px-3 py-2 text-apoyo text-texto shadow-baja">
      <p className="font-semibold">
        {label}: {formatCurrency(mes.cobrado)} cobrados
      </p>
      <p className="flex items-center gap-2">
        <Punto color={series.ganancia} /> Ganancia {formatCurrency(mes.ganancia)}
      </p>
      <p className="flex items-center gap-2">
        <Punto color={series.capital} /> Capital devuelto {formatCurrency(mes.capital)}
      </p>
    </div>
  );
}

/**
 * Cifra principal de Reportes.
 * @param {Object} props
 * @param {string} props.titulo - Qué es
 * @param {number} props.monto - Importe
 * @param {string} props.detalle - De dónde sale
 */
const Cifra = ({ titulo, monto, detalle }) => (
  <div className="bg-superficie border border-borde rounded-tarjeta p-5">
    <p className="text-apoyo text-texto-secundario">{titulo}</p>
    <p className="text-monto text-texto">{formatCurrency(monto)}</p>
    <p className="text-apoyo text-texto-secundario">{detalle}</p>
  </div>
);

/**
 * Reportes: abre con la ganancia (intereses ya cobrados) del mes y de los últimos meses; después cuánto se cobró por mes
 * y cómo está la cartera. No repite los totales de Inicio (cobros de hoy y atrasos).
 */
function ReportesPage() {
  const { datos, cargando, error, recargar } = useCarga(cargarReportes, 'No se pudieron cargar los reportes');

  return (
    <div className="space-y-6">
      <h1 className="text-titulo text-texto">Reportes</h1>
      {!datos ? (
        <Contenido
          cargando={cargando}
          error={error}
          onReintentar={recargar}
          esqueleto={<Esqueleto filas={3} alto="h-32" className="grid gap-4 sm:grid-cols-2" />}
        />
      ) : (
        <Reportes {...datos} />
      )}
    </div>
  );
}

/**
 * Contenido de Reportes con los datos cargados.
 * @param {Object} props
 * @param {Object} props.reporte - Cuotas cobradas, por cobrar y vencidas (cantidad y monto)
 * @param {Array<{ mes: string, cobrado: number, ganancia: number, capital: number }>} props.ganancias - Por mes
 */
function Reportes({ reporte, ganancias }) {
  const mesActual = ganancias.at(-1);
  const gananciaDelPeriodo = ganancias.reduce((suma, g) => suma + g.ganancia, 0);
  const sinCobros = ganancias.every((g) => g.cobrado === 0);

  const cartera = [
    {
      nombre: 'Cobrado',
      color: series.ganancia,
      monto: Number(reporte.montoPagadas) || 0,
      cuotas: reporte.cantidadPagadas,
    },
    {
      nombre: 'Por cobrar',
      color: series.capital,
      monto: Number(reporte.montoPendientes) || 0,
      cuotas: reporte.cantidadPendientes,
    },
    {
      nombre: 'Atrasado',
      color: series.vencido,
      monto: Number(reporte.montoVencidas) || 0,
      cuotas: reporte.cantidadVencidas,
    },
  ];
  const totalCartera = cartera.reduce((suma, c) => suma + c.monto, 0);

  return (
    <>
      <section className="grid gap-4 sm:grid-cols-2" aria-label="Ganancia">
        <Cifra
          titulo={`Ganancia de ${NOMBRE_DEL_MES[mesActual?.mes] ?? 'este mes'}`}
          monto={mesActual?.ganancia ?? 0}
          detalle="Intereses ya cobrados este mes."
        />
        <Cifra
          titulo={`Ganancia de los últimos ${MESES} meses`}
          monto={gananciaDelPeriodo}
          detalle="Intereses ya cobrados, sin contar el capital que te devolvieron."
        />
      </section>

      <section className="bg-superficie border border-borde rounded-tarjeta p-5">
        <h2 className="text-seccion text-texto">Cobrado por mes</h2>
        <p className="text-apoyo text-texto-secundario mb-3">Cada barra es lo que cobraste ese mes.</p>
        {sinCobros ? (
          <p className="py-10 text-center text-texto-secundario">Todavía no cobraste ninguna cuota.</p>
        ) : (
          <>
            <ul className="mb-3 flex flex-wrap gap-x-5 gap-y-1 text-apoyo text-texto">
              <li className="flex items-center gap-2">
                <Punto color={series.ganancia} /> Ganancia
              </li>
              <li className="flex items-center gap-2">
                <Punto color={series.capital} /> Capital devuelto
              </li>
            </ul>
            <div aria-hidden="true">
              <ResponsiveContainer width="100%" height={240}>
                <BarChart data={ganancias} barCategoryGap="30%">
                  <CartesianGrid stroke={colores['fondo-suave']} vertical={false} />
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
                    width={48}
                    tickFormatter={(v) => (v >= 1000 ? `$${Math.round(v / 1000)}k` : `$${v}`)}
                  />
                  <Tooltip content={<DetalleDelMes />} cursor={{ fill: colores['fondo-suave'] }} />
                  <Bar
                    dataKey="ganancia"
                    stackId="mes"
                    fill={series.ganancia}
                    stroke={colores.superficie}
                    strokeWidth={2}
                    maxBarSize={40}
                  />
                  <Bar
                    dataKey="capital"
                    stackId="mes"
                    fill={series.capital}
                    stroke={colores.superficie}
                    strokeWidth={2}
                    radius={[4, 4, 0, 0]}
                    maxBarSize={40}
                  />
                </BarChart>
              </ResponsiveContainer>
            </div>
            <details className="mt-3">
              <summary className="cursor-pointer text-apoyo font-medium text-marca">Ver en tabla</summary>
              <table className="mt-2 w-full text-apoyo text-texto">
                <thead>
                  <tr className="border-b border-borde text-left text-texto-secundario">
                    <th className="py-1 font-medium">Mes</th>
                    <th className="py-1 text-right font-medium">Cobrado</th>
                    <th className="py-1 text-right font-medium">Ganancia</th>
                    <th className="py-1 text-right font-medium">Capital</th>
                  </tr>
                </thead>
                <tbody>
                  {ganancias.map((g) => (
                    <tr key={g.mes} className="border-b border-borde last:border-0">
                      <td className="py-1">{g.mes}</td>
                      <td className="py-1 text-right">{formatCurrency(g.cobrado)}</td>
                      <td className="py-1 text-right">{formatCurrency(g.ganancia)}</td>
                      <td className="py-1 text-right">{formatCurrency(g.capital)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </details>
          </>
        )}
      </section>

      <section className="bg-superficie border border-borde rounded-tarjeta p-5">
        <h2 className="text-seccion text-texto">Cómo está tu cartera</h2>
        <p className="text-apoyo text-texto-secundario mb-3">
          Todas las cuotas de tus préstamos: {formatCurrency(totalCartera)}.
        </p>
        {totalCartera === 0 ? (
          <p className="py-6 text-center text-texto-secundario">Todavía no diste ningún préstamo.</p>
        ) : (
          <>
            <div className="flex h-4 w-full gap-0.5 overflow-hidden rounded-full" aria-hidden="true">
              {cartera
                .filter((c) => c.monto > 0)
                .map((c) => (
                  <div
                    key={c.nombre}
                    style={{ width: `${(c.monto / totalCartera) * 100}%`, backgroundColor: c.color }}
                  />
                ))}
            </div>
            <ul className="mt-4 space-y-2">
              {cartera.map((c) => (
                <li key={c.nombre} className="flex items-center gap-3 text-cuerpo text-texto">
                  <Punto color={c.color} />
                  <span className="flex-1">
                    {c.nombre}
                    <span className="block text-apoyo text-texto-secundario">
                      {c.cuotas} {c.cuotas === 1 ? 'cuota' : 'cuotas'} · {Math.round((c.monto / totalCartera) * 100)} %
                    </span>
                  </span>
                  <span className="font-semibold">{formatCurrency(c.monto)}</span>
                </li>
              ))}
            </ul>
          </>
        )}
      </section>
    </>
  );
}

export default ReportesPage;
