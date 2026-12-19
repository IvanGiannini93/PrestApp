import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import Modal, { AccionesModal } from '../common/Modal';
import Button from '../common/Button';
import Alerta from '../common/Alerta';
import StatusBadge from '../common/StatusBadge';
import { useAvisos } from '../../hooks/useAvisos';
import { MEDIOS_PAGO, registrarPago } from '../../api/pagoApi';
import { diasHasta, formatCurrency, formatFechaLarga } from '../../utils/formatters';
import { mensajeDeError } from '../../utils/respuestas';

/**
 * Cobro de una cuota: nombra al cliente, muestra monto y vencimiento, deja elegir el medio de pago a la vista
 * y avisa si quedan cuotas anteriores impagas (deja seguir igual).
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
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (cuota) {
      setMedioPago('EFECTIVO');
      setError('');
    }
  }, [cuota]);

  const cliente = `${prestamo.clienteNombre} ${prestamo.clienteApellido ?? ''}`.trim();
  const anterioresImpagas = cuota
    ? (prestamo.cuotas || []).filter(
        (c) => (c.estado === 'PENDIENTE' || c.estado === 'EN_MORA') && c.numeroCuota < cuota.numeroCuota
      )
    : [];

  const cobrar = async () => {
    setEnviando(true);
    setError('');
    try {
      await registrarPago(cuota.id, medioPago);
      avisar(`Cobraste ${formatCurrency(cuota.monto)} de ${cliente}, cuota ${cuota.numeroCuota}`, {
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
              <p className="text-monto text-texto">{formatCurrency(cuota.monto)}</p>
              <StatusBadge status={cuota.estado} fechaVencimiento={cuota.fechaVencimiento} />
            </div>
            <p className="text-apoyo text-texto-secundario first-letter:uppercase">
              {diasHasta(cuota.fechaVencimiento) < 0 ? 'Venció el' : 'Vence el'}{' '}
              {formatFechaLarga(cuota.fechaVencimiento)} · cuota {cuota.numeroCuota} de {prestamo.totalCuotas}
            </p>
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
            <Button onClick={cobrar} disabled={enviando}>
              {enviando ? 'Cobrando...' : `Cobrar ${formatCurrency(cuota.monto)}`}
            </Button>
          </AccionesModal>
        </div>
      )}
    </Modal>
  );
}

export default CobrarCuotaModal;
