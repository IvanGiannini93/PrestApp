import { useNavigate } from 'react-router-dom';
import { CalendarCheck, ChartColumn, HandCoins, UserPlus } from 'lucide-react';
import { useAuth } from '../../hooks/useAuth';
import { useCarga } from '../../hooks/useCarga';
import { getProximasCuotas, getReporteCobranza } from '../../api/reporteApi';
import { formatCurrency, formatDate } from '../../utils/formatters';
import StatusBadge from '../../components/common/StatusBadge';
import Button from '../../components/common/Button';
import Table from '../../components/common/Table';
import Contenido from '../../components/common/Contenido';
import Esqueleto from '../../components/common/Esqueleto';
import EstadoVacio from '../../components/common/EstadoVacio';

const cargarReporte = () => getReporteCobranza().then((res) => res.data.data);
const cargarProximas = () => getProximasCuotas(5).then((res) => res.data.data || []);

const METRICAS = [
  { titulo: 'Cobrado', monto: 'montoPagadas', cantidad: 'cantidadPagadas', color: 'text-exito' },
  { titulo: 'Pendiente', monto: 'montoPendientes', cantidad: 'cantidadPendientes', color: 'text-aviso' },
  { titulo: 'Vencido', monto: 'montoVencidas', cantidad: 'cantidadVencidas', color: 'text-error' },
];

const COLUMNAS_CUOTAS = [
  { key: 'clienteNombre', label: 'Cliente' },
  { key: 'cuota', label: 'Cuota' },
  { key: 'monto', label: 'Monto' },
  { key: 'fechaVencimiento', label: 'Vencimiento' },
  { key: 'estado', label: 'Estado' },
];

/** Celdas de la tabla de próximas cuotas. */
const celdaCuota = (cuota, columna) => {
  switch (columna) {
    case 'cuota':
      return `#${cuota.numeroCuota} de ${cuota.totalCuotas}`;
    case 'monto':
      return <span className="font-semibold">{formatCurrency(cuota.monto)}</span>;
    case 'fechaVencimiento':
      return formatDate(cuota.fechaVencimiento);
    case 'estado':
      return <StatusBadge status={cuota.estado} fechaVencimiento={cuota.fechaVencimiento} />;
    default:
      return cuota[columna];
  }
};

/**
 * Dashboard principal del administrador.
 */
function DashboardPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const reporte = useCarga(cargarReporte, 'No se pudo cargar el resumen de cobranza');
  const proximas = useCarga(cargarProximas, 'No se pudieron cargar las próximas cuotas');

  const hoy = new Date();
  const opcionesFecha = { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' };
  const fechaFormateada = hoy.toLocaleDateString('es-AR', opcionesFecha);

  return (
    <div>
      {/* Header con saludo */}
      <div className="bg-gradient-to-r from-primary-700 to-primary-600 rounded-xl p-6 mb-6 text-white">
        <h2 className="text-xl font-bold">Hola, {user?.displayName || user?.username}</h2>
        <p className="text-primary-200 text-sm mt-1 capitalize">{fechaFormateada}</p>
      </div>

      {/* Atajos */}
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
      <section className="mb-6" aria-label="Resumen de cobranza">
        <Contenido
          cargando={reporte.cargando}
          error={reporte.error}
          onReintentar={reporte.recargar}
          esqueleto={<Esqueleto filas={3} alto="h-24" className="grid grid-cols-1 md:grid-cols-3 gap-4" />}
        >
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            {METRICAS.map(({ titulo, monto, cantidad, color }) => (
              <div key={titulo} className="bg-superficie rounded-tarjeta border border-borde p-4">
                <p className="text-minimo text-texto-secundario uppercase tracking-wide">{titulo}</p>
                <p className={`text-xl font-bold mt-1 ${color}`}>{formatCurrency(reporte.datos?.[monto])}</p>
                <p className="text-minimo text-texto-secundario mt-1">{reporte.datos?.[cantidad]} cuotas</p>
              </div>
            ))}
          </div>
        </Contenido>
      </section>

      {/* Próximas cuotas */}
      <section className="bg-superficie rounded-tarjeta border border-borde overflow-hidden">
        <div className="px-6 py-4 border-b border-borde">
          <h3 className="text-apoyo font-semibold text-texto uppercase tracking-wide">Próximas cuotas a cobrar</h3>
        </div>
        <Contenido
          cargando={proximas.cargando}
          error={proximas.error}
          onReintentar={proximas.recargar}
          vacio={proximas.datos?.length === 0}
          estadoVacio={
            <EstadoVacio
              icono={CalendarCheck}
              titulo="No hay cuotas por cobrar en los próximos días"
              texto="Cuando crees un préstamo, sus cuotas van a aparecer acá."
            />
          }
          esqueleto={<Esqueleto filas={5} className="p-4 space-y-3" />}
        >
          <Table
            columns={COLUMNAS_CUOTAS}
            data={(proximas.datos || []).map((c) => ({ ...c, id: c.cuotaId }))}
            renderCell={celdaCuota}
          />
        </Contenido>
      </section>
    </div>
  );
}

export default DashboardPage;
