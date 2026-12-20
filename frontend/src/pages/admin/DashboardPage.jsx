import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { CalendarCheck, ChevronDown, HandCoins, UserPlus } from 'lucide-react';
import { useAuth } from '../../hooks/useAuth';
import { useAvisos } from '../../hooks/useAvisos';
import { useCarga } from '../../hooks/useCarga';
import { getAtrasadas, getContadoresPrestamos, getProximasCuotas } from '../../api/reporteApi';
import { getClientes } from '../../api/clienteApi';
import { configuracionRevisada } from '../../utils/primerosPasos';
import PrimerosPasos from '../../components/admin/PrimerosPasos';
import { getPrestamo } from '../../api/prestamoApi';
import { cantidad, diasHasta, enlaceWhatsApp, formatCurrency, formatFechaLarga } from '../../utils/formatters';
import { mensajeDeError } from '../../utils/respuestas';
import Button from '../../components/common/Button';
import Contenido from '../../components/common/Contenido';
import Esqueleto from '../../components/common/Esqueleto';
import EstadoVacio from '../../components/common/EstadoVacio';
import CuotaACobrar from '../../components/admin/CuotaACobrar';
import CobrarCuotaModal from '../../components/admin/CobrarCuotaModal';

/** Días hacia adelante que muestra «Próximos días». */
const DIAS_PROXIMOS = 7;

/** Préstamos atrasados por página: los primeros llegan con Inicio y el resto con «Ver más». */
const ATRASADAS_POR_PAGINA = 20;

const paginaDeAtrasadas = (pagina) => getAtrasadas(pagina, ATRASADAS_POR_PAGINA).then((res) => res.data.data);

/**
 * Cuotas que vencen desde hoy, la primera página de atrasadas (con el total de toda la cartera) y cuántos clientes y
 * préstamos hay: sin ningún préstamo, Inicio muestra la bienvenida en lugar de los cobros.
 */
const cargarCobros = async () => {
  const [contadores, clientes] = await Promise.all([
    getContadoresPrestamos().then((res) => res.data.data || {}),
    getClientes(0, 1).then((res) => res.data.data?.totalElements ?? 0),
  ]);
  const prestamos = Object.values(contadores).reduce((suma, n) => suma + n, 0);
  if (prestamos === 0) return { prestamos, clientes, proximas: [], atrasadas: null };
  const [proximas, atrasadas] = await Promise.all([
    getProximasCuotas(50).then((res) => res.data.data || []),
    paginaDeAtrasadas(0),
  ]);
  return { prestamos, clientes, proximas, atrasadas };
};

/**
 * Datos de la fila de un préstamo atrasado: total de sus cuotas en mora, días de la más vieja y esa cuota, que es la
 * que se cobra primero.
 * @param {Object} a - Préstamo atrasado (`/reportes/atrasadas`)
 * @returns {Object} Datos para `CuotaACobrar`
 */
function filaAtrasada(a) {
  const una = a.cuotasAtrasadas === 1;
  const cuales = una ? `la cuota ${a.numeroCuota}` : cantidad(a.cuotasAtrasadas, 'cuota');
  return {
    ...a,
    // El total es de todas; el cobro, de a una, empezando por la más vieja.
    etiquetaCobrar: una ? 'Cobrar' : `Cobrar cuota ${a.numeroCuota}`,
    detalle: `${una ? `Cuota ${a.numeroCuota}` : cantidad(a.cuotasAtrasadas, 'cuota')} · ${cantidad(a.diasDeAtraso, 'día')} de atraso`,
    whatsapp: enlaceWhatsApp(
      a.clienteTelefono,
      `Hola ${a.clienteNombre}, te escribo por ${cuales} de tu préstamo, que está atrasada. En total son ${formatCurrency(a.totalAtrasado)}.`
    ),
  };
}

/**
 * Bloque de Inicio con título, cantidad y total.
 * @param {Object} props
 * @param {string} props.titulo - Título de la sección
 * @param {number} props.cantidad - Filas
 * @param {number} [props.total] - Suma de montos
 * @param {string} props.vacio - Texto si no hay filas
 * @param {React.ReactNode} props.children - Filas (`CuotaACobrar`)
 */
function Seccion({ titulo, cantidad, total, vacio, children }) {
  return (
    <section className="bg-superficie border border-borde rounded-tarjeta">
      <div className="flex items-baseline justify-between gap-3 px-5 pt-4 pb-2">
        <h2 className="text-minimo uppercase tracking-wider text-texto-secundario">
          {titulo} ({cantidad})
        </h2>
        {cantidad > 0 && total !== undefined && (
          <p className="text-apoyo font-semibold text-texto">{formatCurrency(total)}</p>
        )}
      </div>
      {cantidad > 0 ? (
        <ul className="divide-y divide-borde">{children}</ul>
      ) : (
        <p className="px-5 pb-4 text-apoyo text-texto-secundario">{vacio}</p>
      )}
    </section>
  );
}

/**
 * Inicio del admin: cuánto hay para cobrar hoy, las atrasadas (con WhatsApp), las de hoy y las de los próximos días,
 * cada una con «Cobrar», que abre el cobro sin salir de la pantalla.
 */
function DashboardPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const { avisar } = useAvisos();
  const { datos, cargando, error, recargar } = useCarga(cargarCobros, 'No se pudieron cargar los cobros');
  const [cobro, setCobro] = useState(null);
  const [buscando, setBuscando] = useState(null);
  // Páginas de atrasadas pedidas con «Ver más», después de la primera (que llega con la carga).
  const [mas, setMas] = useState({ filas: [], pagina: 0, ultima: null });
  const [cargandoMas, setCargandoMas] = useState(false);

  const primera = datos?.atrasadas?.pagina;
  const atrasadas = [...(primera?.content || []), ...mas.filas].map(filaAtrasada);
  const quedanAtrasadas = !(mas.ultima ?? primera?.last ?? true);
  const proximas = datos?.proximas || [];
  const hoy = proximas.filter((c) => diasHasta(c.fechaVencimiento) === 0);
  const proximosDias = proximas.filter((c) => {
    const dias = diasHasta(c.fechaVencimiento);
    return dias > 0 && dias <= DIAS_PROXIMOS;
  });
  const sumar = (filas) => filas.reduce((suma, c) => suma + Number(c.saldo ?? c.monto), 0);

  /** Después de un cobro: todo de nuevo desde la primera página. */
  const refrescar = () => {
    setMas({ filas: [], pagina: 0, ultima: null });
    recargar();
  };

  const verMasAtrasadas = async () => {
    setCargandoMas(true);
    try {
      const { pagina } = await paginaDeAtrasadas(mas.pagina + 1);
      setMas((antes) => ({
        filas: [...antes.filas, ...pagina.content],
        pagina: antes.pagina + 1,
        ultima: pagina.last,
      }));
    } catch (err) {
      avisar(mensajeDeError(err, 'No se pudieron cargar más atrasadas'), { tipo: 'error' });
    } finally {
      setCargandoMas(false);
    }
  };

  /** El cobro necesita el préstamo con sus cuotas: se pide antes de abrirlo. */
  const abrirCobro = async (prestamoId, cuotaId) => {
    setBuscando(cuotaId);
    try {
      const prestamo = (await getPrestamo(prestamoId)).data.data;
      const cuota = prestamo.cuotas?.find((c) => c.id === cuotaId);
      if (!cuota) {
        avisar('No se encontró esa cuota. Actualizá la página.', { tipo: 'error' });
        return;
      }
      setCobro({ prestamo, cuota });
    } catch (err) {
      avisar(mensajeDeError(err, 'No se pudo abrir el cobro'), { tipo: 'error' });
    } finally {
      setBuscando(null);
    }
  };

  const filaProxima = (c, detalle) => (
    <CuotaACobrar
      key={c.cuotaId}
      cliente={c.clienteNombre}
      monto={c.saldo ?? c.monto}
      detalle={detalle}
      onCobrar={() => abrirCobro(c.prestamoId, c.cuotaId)}
      buscando={buscando === c.cuotaId}
    />
  );

  return (
    <div className="max-w-5xl space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-titulo text-texto">Hola, {user?.displayName || user?.username}</h1>
        {/* En celular, el (+) de la barra inferior hace lo mismo. */}
        <div className="hidden lg:flex gap-2">
          <Button variant="secundario" icono={UserPlus} onClick={() => navigate('/admin/clientes?nuevo=true')}>
            Nuevo cliente
          </Button>
          <Button icono={HandCoins} onClick={() => navigate('/admin/prestamos?nuevo=true')}>
            Nuevo préstamo
          </Button>
        </div>
      </div>

      {datos?.prestamos === 0 && (
        <PrimerosPasos
          prestamista={user?.prestamista || 'PrestApp'}
          pasos={[
            {
              titulo: 'Revisá tus montos y tasas',
              texto: 'Los límites que vas a usar al dar préstamos.',
              hecho: configuracionRevisada(user?.prestamista),
              onClick: () => navigate('/admin/configuracion'),
            },
            {
              titulo: 'Cargá tu primer cliente',
              texto: 'Nombre, documento y teléfono.',
              hecho: datos.clientes > 0,
              onClick: () => navigate('/admin/clientes?nuevo=true'),
            },
            {
              titulo: 'Creá el primer préstamo',
              texto: 'Elegís el cliente, el monto y las cuotas.',
              hecho: false,
              onClick: () => navigate('/admin/prestamos?nuevo=true'),
            },
          ]}
        />
      )}

      {datos?.prestamos !== 0 && (
        <Contenido
          cargando={cargando}
          error={error}
          onReintentar={refrescar}
          vacio={datos && atrasadas.length === 0 && proximas.length === 0}
          estadoVacio={
            <EstadoVacio
              icono={CalendarCheck}
              titulo="No hay cuotas por cobrar"
              texto="Cuando des un préstamo, sus cuotas van a aparecer acá el día que vencen."
            />
          }
          esqueleto={<Esqueleto filas={3} alto="h-32" />}
        >
          <div className="space-y-4">
            <section
              aria-label="Para cobrar hoy"
              className="flex items-baseline justify-between gap-3 bg-superficie border border-borde rounded-tarjeta px-5 py-4"
            >
              <p className="text-cuerpo text-texto">Para cobrar hoy</p>
              <p className="text-monto text-texto">{formatCurrency(sumar(hoy))}</p>
            </section>

            <div className="grid gap-4 lg:grid-cols-2 lg:items-start">
              <Seccion
                titulo="Atrasadas"
                cantidad={primera?.totalElements ?? 0}
                total={Number(datos?.atrasadas?.totalAtrasado ?? 0)}
                vacio="Nadie está atrasado."
              >
                {atrasadas.map((a) => (
                  <CuotaACobrar
                    key={a.prestamoId}
                    cliente={a.clienteNombre}
                    monto={a.totalAtrasado}
                    detalle={a.detalle}
                    onCobrar={() => abrirCobro(a.prestamoId, a.cuotaId)}
                    buscando={buscando === a.cuotaId}
                    etiquetaCobrar={a.etiquetaCobrar}
                    whatsapp={a.whatsapp}
                  />
                ))}
                {quedanAtrasadas && (
                  <li className="flex justify-center px-5 py-3">
                    <Button variant="texto" cargando={cargandoMas} onClick={verMasAtrasadas}>
                      Ver más atrasadas ({(primera?.totalElements ?? 0) - atrasadas.length} más)
                    </Button>
                  </li>
                )}
              </Seccion>

              <Seccion titulo="Hoy" cantidad={hoy.length} total={sumar(hoy)} vacio="No vence ninguna cuota hoy.">
                {hoy.map((c) => filaProxima(c, `Cuota ${c.numeroCuota} de ${c.totalCuotas}`))}
              </Seccion>
            </div>

            {proximosDias.length > 0 && (
              <details className="group bg-superficie border border-borde rounded-tarjeta">
                <summary className="flex items-center justify-between gap-3 px-5 min-h-14 cursor-pointer list-none">
                  <span className="text-minimo uppercase tracking-wider text-texto-secundario">
                    Próximos {DIAS_PROXIMOS} días ({proximosDias.length})
                  </span>
                  <span className="flex items-center gap-2 text-apoyo font-semibold text-texto">
                    {formatCurrency(sumar(proximosDias))}
                    <ChevronDown size={20} className="transition-transform group-open:rotate-180" aria-hidden="true" />
                  </span>
                </summary>
                <ul className="divide-y divide-borde border-t border-borde">
                  {proximosDias.map((c) =>
                    filaProxima(
                      c,
                      `${formatFechaLarga(c.fechaVencimiento)} · cuota ${c.numeroCuota} de ${c.totalCuotas}`
                    )
                  )}
                </ul>
              </details>
            )}
          </div>
        </Contenido>
      )}

      {cobro && (
        <CobrarCuotaModal
          cuota={cobro.cuota}
          prestamo={cobro.prestamo}
          onClose={() => setCobro(null)}
          onCobrado={() => {
            setCobro(null);
            refrescar();
          }}
          enlazarPrestamo
        />
      )}
    </div>
  );
}

export default DashboardPage;
