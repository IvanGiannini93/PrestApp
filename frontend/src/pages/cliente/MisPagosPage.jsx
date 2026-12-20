import { ChevronDown, ReceiptText } from 'lucide-react';
import { useCarga } from '../../hooks/useCarga';
import Contenido from '../../components/common/Contenido';
import EstadoVacio from '../../components/common/EstadoVacio';
import StatusBadge from '../../components/common/StatusBadge';
import { conCuotas, getMiHistorial, getMiPrestamo } from '../../api/portalApi';
import { cantidad, formatCurrency, formatDate, formatFechaLarga } from '../../utils/formatters';

/**
 * Todos los préstamos del cliente con sus cuotas: los vigentes y, aparte, los terminados y cancelados.
 * @returns {Promise<{ vigentes: Array, cerrados: Array }>} Préstamos con `cuotas`
 */
const cargarPagos = async () => {
  const [vigentes, completados, cancelados] = await Promise.all([
    getMiPrestamo(),
    getMiHistorial('COMPLETADO'),
    getMiHistorial('CANCELADO'),
  ]);
  const lista = (res) => res.data.data || [];
  return {
    vigentes: await conCuotas(lista(vigentes)),
    cerrados: await conCuotas([...lista(completados), ...lista(cancelados)]),
  };
};

/**
 * Cuotas pagadas de todos los préstamos, de la más reciente a la más vieja.
 * @param {Array} prestamos - Préstamos con cuotas
 * @returns {Array<{ cuota: Object, prestamo: Object }>} Cuotas pagadas con su préstamo
 */
const cuotasPagadas = (prestamos) =>
  prestamos
    .flatMap((prestamo) => prestamo.cuotas.filter((c) => c.fechaPago).map((cuota) => ({ cuota, prestamo })))
    // Las fechas yyyy-MM-dd se ordenan bien como texto.
    .sort((a, b) => b.cuota.fechaPago.localeCompare(a.cuota.fechaPago) || b.cuota.numeroCuota - a.cuota.numeroCuota);

/**
 * Pagos del cliente: cada cuota pagada con su fecha; al final, plegados, los préstamos terminados y cancelados.
 */
function MisPagosPage() {
  const { datos, cargando, error, recargar } = useCarga(cargarPagos, 'No se pudieron cargar tus pagos');
  const todos = datos ? [...datos.vigentes, ...datos.cerrados] : [];
  const pagos = cuotasPagadas(todos);
  // Con más de un préstamo, cada pago dice de cuál es.
  const nombres = new Map(todos.map((p) => [p.id, `Préstamo de ${formatCurrency(p.monto)}`]));
  const varios = todos.length > 1;

  return (
    <div className="max-w-xl space-y-6">
      <h1 className="text-titulo text-texto">Pagos</h1>
      <Contenido
        cargando={cargando}
        error={error}
        onReintentar={recargar}
        vacio={datos && pagos.length === 0 && datos.cerrados.length === 0}
        estadoVacio={
          <EstadoVacio
            icono={ReceiptText}
            titulo="Todavía no registraste pagos"
            texto="Cuando tu prestamista registre un pago, lo vas a ver acá con su fecha."
          />
        }
      >
        {pagos.length > 0 ? (
          <ul className="bg-superficie border border-borde rounded-tarjeta divide-y divide-borde">
            {pagos.map(({ cuota, prestamo }) => (
              <li key={cuota.id} className="flex items-start justify-between gap-3 px-5 py-3">
                <div className="min-w-0">
                  <p className="text-cuerpo text-texto">Cuota {cuota.numeroCuota}</p>
                  <p className="text-apoyo text-texto-secundario">
                    Pagada el {formatFechaLarga(cuota.fechaPago)}
                    {varios && ` · ${nombres.get(prestamo.id)}`}
                  </p>
                </div>
                <p className="text-cuerpo font-medium text-texto whitespace-nowrap">{formatCurrency(cuota.monto)}</p>
              </li>
            ))}
          </ul>
        ) : (
          <p className="text-apoyo text-texto-secundario">Todavía no registraste pagos de tus préstamos vigentes.</p>
        )}

        {datos?.cerrados.length > 0 && (
          <details className="group bg-superficie border border-borde rounded-tarjeta">
            <summary className="flex items-center justify-between gap-3 px-5 min-h-14 cursor-pointer list-none text-cuerpo text-texto">
              Préstamos terminados y cancelados ({datos.cerrados.length})
              <ChevronDown size={20} className="transition-transform group-open:rotate-180" aria-hidden="true" />
            </summary>
            <ul className="divide-y divide-borde border-t border-borde">
              {datos.cerrados.map((p) => (
                <li key={p.id} className="flex items-center justify-between gap-3 px-5 py-3">
                  <div>
                    <p className="text-cuerpo text-texto">{formatCurrency(p.monto)}</p>
                    <p className="text-apoyo text-texto-secundario">
                      {p.cuotasPagadas} de {cantidad(p.totalCuotas, 'cuota')} · desde el {formatDate(p.fechaInicio)}
                    </p>
                  </div>
                  <StatusBadge status={p.estado} />
                </li>
              ))}
            </ul>
          </details>
        )}
      </Contenido>
    </div>
  );
}

export default MisPagosPage;
