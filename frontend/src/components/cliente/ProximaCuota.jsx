import StatusBadge from '../common/StatusBadge';
import { cuantoFalta, diasHasta, formatCurrency, formatFechaLarga } from '../../utils/formatters';

/**
 * Lo primero que ve el cliente: cuánto paga y cuándo. Si hay una cuota atrasada, ocupa este lugar.
 * @param {Object} props
 * @param {Object} props.cuota - Cuota a mostrar (`CuotaResponse`)
 * @param {number} props.totalCuotas - Cuotas del préstamo, para «cuota N de M»
 */
function ProximaCuota({ cuota, totalCuotas }) {
  const atrasada = cuota.estado === 'EN_MORA';
  return (
    <section
      aria-labelledby="titulo-proxima-cuota"
      className={`bg-superficie border rounded-tarjeta p-5 ${atrasada ? 'border-error border-l-4' : 'border-borde'}`}
    >
      <div className="flex items-start justify-between gap-3">
        <h2 id="titulo-proxima-cuota" className="text-minimo uppercase tracking-wider text-texto-secundario">
          {atrasada ? 'Cuota atrasada' : 'Tu próxima cuota'}
        </h2>
        <StatusBadge status={cuota.estado} fechaVencimiento={cuota.fechaVencimiento} />
      </div>
      <p className="text-monto text-texto mt-1">{formatCurrency(cuota.saldo ?? cuota.monto)}</p>
      {Number(cuota.montoPagado) > 0 && (
        <p className="text-apoyo text-texto-secundario">
          Ya pagaste {formatCurrency(cuota.montoPagado)} de {formatCurrency(cuota.monto)}
        </p>
      )}
      <p className="text-cuerpo text-texto first-letter:uppercase">
        {diasHasta(cuota.fechaVencimiento) < 0 ? 'Venció el' : 'Vence el'} {formatFechaLarga(cuota.fechaVencimiento)}
      </p>
      <p className="text-apoyo text-texto-secundario mt-1">
        Cuota {cuota.numeroCuota} de {totalCuotas} · {cuantoFalta(cuota.fechaVencimiento)}
      </p>
      {atrasada && <p className="text-apoyo text-error mt-3">Comunicate con tu prestamista para ponerte al día.</p>}
    </section>
  );
}

export default ProximaCuota;
