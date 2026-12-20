import { ChevronDown, ReceiptText } from 'lucide-react';
import { useCarga } from '../../hooks/useCarga';
import Contenido from '../../components/common/Contenido';
import EstadoVacio from '../../components/common/EstadoVacio';
import StatusBadge from '../../components/common/StatusBadge';
import { getMiHistorial, getMiPrestamo, getMisPagos } from '../../api/portalApi';
import { etiquetaMedioPago } from '../../api/pagoApi';
import { cantidad, formatCurrency, formatDate, formatFechaLarga } from '../../utils/formatters';

/**
 * Pagos del cliente (ya ordenados por el backend) y sus préstamos: los vigentes y, aparte, los terminados y cancelados.
 * @returns {Promise<{ pagos: Array, vigentes: Array, cerrados: Array }>} Pagos y préstamos
 */
const cargarPagos = async () => {
  const [pagos, vigentes, completados, cancelados] = await Promise.all([
    getMisPagos(),
    getMiPrestamo(),
    getMiHistorial('COMPLETADO'),
    getMiHistorial('CANCELADO'),
  ]);
  const lista = (res) => res.data.data || [];
  return { pagos: lista(pagos), vigentes: lista(vigentes), cerrados: [...lista(completados), ...lista(cancelados)] };
};

/**
 * Pagos del cliente: cada uno con su fecha, medio y número de comprobante; los anulados, tachados y con su motivo.
 * Al final, plegados, los préstamos terminados y cancelados.
 */
function MisPagosPage() {
  const { datos, cargando, error, recargar } = useCarga(cargarPagos, 'No se pudieron cargar tus pagos');
  const todos = datos ? [...datos.vigentes, ...datos.cerrados] : [];
  const pagos = datos?.pagos || [];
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
            texto="Cuando tu prestamista registre un pago, lo vas a ver acá con su fecha y su comprobante."
          />
        }
      >
        {pagos.length > 0 ? (
          <ul className="bg-superficie border border-borde rounded-tarjeta divide-y divide-borde">
            {pagos.map((pago) => (
              <li key={pago.id} className="flex items-start justify-between gap-3 px-5 py-3">
                <div className="min-w-0">
                  <p className="text-cuerpo text-texto">
                    Cuota {pago.numeroCuota} de {pago.totalCuotas}
                    {varios && nombres.has(pago.prestamoId) && ` · ${nombres.get(pago.prestamoId)}`}
                  </p>
                  <p className="text-apoyo text-texto-secundario">
                    {formatFechaLarga(pago.fechaPago)} · {etiquetaMedioPago(pago.medioPago)} · Comprobante N° {pago.id}
                  </p>
                  {pago.anulado && (
                    <p className="text-apoyo text-texto-secundario mt-1">
                      <StatusBadge status="ANULADO" /> {pago.motivoAnulacion}
                    </p>
                  )}
                </div>
                <p
                  className={`text-cuerpo font-medium whitespace-nowrap ${pago.anulado ? 'text-texto-secundario line-through' : 'text-texto'}`}
                >
                  {formatCurrency(pago.monto)}
                </p>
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
