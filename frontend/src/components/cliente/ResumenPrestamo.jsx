import { cantidad, formatCurrency, formatFechaLarga } from '../../utils/formatters';

/** Cuántas cuotas por venir se listan debajo del avance. */
const PROXIMAS_A_MOSTRAR = 3;

/**
 * Un préstamo vigente del cliente: cuánto le falta pagar, el avance y las cuotas que vienen.
 * @param {Object} props
 * @param {Object} props.prestamo - Préstamo con sus cuotas (`PrestamoResponse`)
 * @param {number} [props.omitirCuotaId] - Cuota que ya se muestra arriba como próxima (no se repite)
 * @param {string} [props.titulo] - Título, si el cliente tiene más de un préstamo
 */
function ResumenPrestamo({ prestamo, omitirCuotaId, titulo }) {
  const proximas = prestamo.cuotas
    .filter((c) => c.estado !== 'PAGADA' && c.id !== omitirCuotaId)
    .slice(0, PROXIMAS_A_MOSTRAR);
  const avance = prestamo.totalCuotas ? (prestamo.cuotasPagadas / prestamo.totalCuotas) * 100 : 0;

  return (
    <section className="bg-superficie border border-borde rounded-tarjeta divide-y divide-borde">
      <div className="p-5 space-y-3">
        {titulo && <h2 className="text-seccion text-texto">{titulo}</h2>}
        <div className="flex items-baseline justify-between gap-3">
          <p className="text-cuerpo text-texto">Te falta pagar</p>
          <p className="text-seccion text-texto">{formatCurrency(prestamo.saldoRestante)}</p>
        </div>
        <div>
          <div
            role="progressbar"
            aria-label="Cuotas pagadas"
            aria-valuemin={0}
            aria-valuemax={prestamo.totalCuotas}
            aria-valuenow={prestamo.cuotasPagadas}
            className="h-2 w-full rounded-full bg-fondo-suave overflow-hidden"
          >
            <div className="h-full rounded-full bg-marca" style={{ width: `${avance}%` }} />
          </div>
          <p className="text-apoyo text-texto-secundario mt-1">
            Pagaste {prestamo.cuotasPagadas} de {cantidad(prestamo.totalCuotas, 'cuota')}
          </p>
        </div>
      </div>

      {proximas.length > 0 && (
        <div className="p-5">
          <h3 className="text-apoyo font-semibold text-texto mb-2">Próximas cuotas</h3>
          <ul className="divide-y divide-borde">
            {proximas.map((c) => (
              <li key={c.id} className="flex items-center gap-3 py-2 text-apoyo">
                <span className="w-6 text-texto-secundario">{c.numeroCuota}</span>
                <span className="flex-1 text-texto first-letter:uppercase">{formatFechaLarga(c.fechaVencimiento)}</span>
                <span className="font-medium text-texto">{formatCurrency(c.saldo ?? c.monto)}</span>
              </li>
            ))}
          </ul>
        </div>
      )}

      <div className="px-5 py-3 flex justify-between text-apoyo text-texto-secundario">
        <span>Te prestaron</span>
        <span>{formatCurrency(prestamo.monto)}</span>
      </div>
    </section>
  );
}

export default ResumenPrestamo;
