import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import Modal, { AccionesModal } from '../common/Modal';
import Button from '../common/Button';
import Alerta from '../common/Alerta';
import Input from '../common/Input';
import StatusBadge from '../common/StatusBadge';
import { useAvisos } from '../../hooks/useAvisos';
import { DIAS_HACIA_ATRAS, MEDIOS_PAGO, registrarPago } from '../../api/pagoApi';
import {
  diasHasta,
  fechaEnDias,
  formatCurrency,
  formatDate,
  formatFechaLarga,
  nombreDelCliente,
} from '../../utils/formatters';
import { mensajeDeError } from '../../utils/respuestas';

/**
 * Cobro de una cuota: nombra al cliente, muestra lo que falta y el vencimiento, deja elegir el medio de pago a la
 * vista y avisa si quedan cuotas anteriores impagas (deja seguir igual). Por defecto se cobra lo que falta con fecha de
 * hoy; «Otro monto u otra fecha» abre un pago parcial (nunca más de lo que falta) y la fecha real del cobro.
 * @param {Object} props
 * @param {Object|null} props.cuota - Cuota a cobrar; `null` cierra el modal
 * @param {Object} props.prestamo - Préstamo de la cuota (`clienteNombre`, `clienteApellido`, `cuotas`)
 * @param {Function} props.onClose - Al cerrar sin cobrar
 * @param {Function} props.onCobrado - Después de cobrar (para recargar)
 * @param {boolean} [props.enlazarPrestamo=false] - El aviso de éxito ofrece «Ver préstamo» (fuera del detalle)
 */
function CobrarCuotaModal({ cuota, prestamo, onClose, onCobrado, enlazarPrestamo = false }) {
  const navigate = useNavigate();
  const { avisar } = useAvisos();
  const [medioPago, setMedioPago] = useState('EFECTIVO');
  const [otro, setOtro] = useState(null);
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState('');
  const hoy = fechaEnDias(0);
  const saldo = cuota ? Number(cuota.saldo ?? cuota.monto) : 0;

  useEffect(() => {
    if (cuota) {
      setMedioPago('EFECTIVO');
      setOtro(null);
      setError('');
    }
  }, [cuota]);

  // Lo que se cobra: lo que falta o, con «otro monto», lo escrito.
  const monto = otro ? Number(otro.monto) : saldo;
  const errorMonto = !otro
    ? ''
    : !otro.monto || monto <= 0
      ? 'Escribí cuánto cobraste'
      : monto > saldo
        ? `No puede ser más de lo que falta (${formatCurrency(saldo)})`
        : '';
  const errorFecha =
    otro && (!otro.fecha || otro.fecha > hoy || otro.fecha < fechaEnDias(-DIAS_HACIA_ATRAS))
      ? `Elegí una fecha entre hoy y hace ${DIAS_HACIA_ATRAS} días`
      : '';

  const cliente = nombreDelCliente(prestamo);
  const anterioresImpagas = cuota
    ? (prestamo.cuotas || []).filter(
        (c) => (c.estado === 'PENDIENTE' || c.estado === 'EN_MORA') && c.numeroCuota < cuota.numeroCuota
      )
    : [];

  const cobrar = async () => {
    setEnviando(true);
    setError('');
    try {
      await registrarPago(cuota.id, medioPago, otro ? { monto, fecha: otro.fecha } : {});
      const parcial = monto < saldo ? ` (faltan ${formatCurrency(saldo - monto)})` : '';
      const cuando = otro && otro.fecha !== hoy ? ` el ${formatDate(otro.fecha)}` : '';
      avisar(`Cobraste ${formatCurrency(monto)} de ${cliente}, cuota ${cuota.numeroCuota}${cuando}${parcial}`, {
        accion: enlazarPrestamo
          ? { etiqueta: 'Ver préstamo', onClick: () => navigate(`/admin/prestamos/${prestamo.id}`) }
          : undefined,
      });
      onCobrado();
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo registrar el cobro'));
    } finally {
      setEnviando(false);
    }
  };

  return (
    <Modal
      isOpen={!!cuota}
      onClose={enviando ? () => {} : onClose}
      title={cuota ? `Cobrar cuota ${cuota.numeroCuota} a ${cliente}` : ''}
      variante="formulario"
    >
      {cuota && (
        <div className="space-y-4">
          <div>
            <div className="flex items-start justify-between gap-3">
              <p className="text-monto text-texto">{formatCurrency(saldo)}</p>
              <StatusBadge status={cuota.estado} fechaVencimiento={cuota.fechaVencimiento} />
            </div>
            <p className="text-apoyo text-texto-secundario first-letter:uppercase">
              {diasHasta(cuota.fechaVencimiento) < 0 ? 'Venció el' : 'Vence el'}{' '}
              {formatFechaLarga(cuota.fechaVencimiento)} · cuota {cuota.numeroCuota} de {prestamo.totalCuotas}
            </p>
            {Number(cuota.montoPagado) > 0 && (
              <p className="text-apoyo text-texto-secundario">
                Ya pagó {formatCurrency(cuota.montoPagado)} de {formatCurrency(cuota.monto)}
              </p>
            )}
          </div>

          <fieldset>
            <legend className="text-apoyo font-medium text-texto mb-2">Medio de pago</legend>
            <div className="grid grid-cols-3 gap-2">
              {MEDIOS_PAGO.map((m) => (
                <label key={m.value} className="cursor-pointer">
                  <input
                    type="radio"
                    name="medioPago"
                    value={m.value}
                    checked={medioPago === m.value}
                    onChange={() => setMedioPago(m.value)}
                    className="peer sr-only"
                  />
                  <span className="flex min-h-12 items-center justify-center rounded-campo border border-borde-campo px-2 text-apoyo text-texto text-center peer-checked:border-marca peer-checked:bg-marca-suave peer-checked:font-semibold peer-checked:text-marca-fuerte peer-focus-visible:outline peer-focus-visible:outline-2 peer-focus-visible:outline-offset-2 peer-focus-visible:outline-foco">
                    {m.label}
                  </span>
                </label>
              ))}
            </div>
          </fieldset>

          {otro ? (
            <div className="grid gap-3 sm:grid-cols-2">
              <Input
                label="Monto cobrado"
                type="monto"
                id="montoCobrado"
                value={otro.monto}
                onChange={(e) => setOtro({ ...otro, monto: e.target.value })}
                error={errorMonto}
                ayuda={`Falta ${formatCurrency(saldo)}. Si cobrás menos, la cuota queda con saldo.`}
              />
              <Input
                label="Fecha del cobro"
                type="date"
                id="fechaCobro"
                value={otro.fecha}
                min={fechaEnDias(-DIAS_HACIA_ATRAS)}
                max={hoy}
                onChange={(e) => setOtro({ ...otro, fecha: e.target.value })}
                error={errorFecha}
              />
            </div>
          ) : (
            <button
              type="button"
              className="text-apoyo font-medium text-marca hover:underline min-h-11"
              onClick={() => setOtro({ monto: String(saldo), fecha: hoy })}
            >
              Otro monto u otra fecha
            </button>
          )}

          {anterioresImpagas.length > 0 && (
            <Alerta tipo="aviso">
              {anterioresImpagas.length === 1
                ? `La cuota ${anterioresImpagas[0].numeroCuota} todavía no está pagada.`
                : `Las cuotas ${anterioresImpagas.map((c) => c.numeroCuota).join(', ')} todavía no están pagadas.`}{' '}
              Podés cobrar esta igual o volver y cobrar primero la anterior.
            </Alerta>
          )}

          {error && <Alerta tipo="error">{error}</Alerta>}

          <AccionesModal>
            <Button variant="secundario" onClick={onClose} disabled={enviando}>
              Volver
            </Button>
            <Button onClick={cobrar} cargando={enviando} disabled={!!errorMonto || !!errorFecha}>
              {`Cobrar ${formatCurrency(monto || 0)}`}
            </Button>
          </AccionesModal>
        </div>
      )}
    </Modal>
  );
}

export default CobrarCuotaModal;
