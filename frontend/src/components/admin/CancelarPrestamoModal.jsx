import Modal, { AccionesModal } from '../common/Modal';
import Button from '../common/Button';
import { formatCurrency } from '../../utils/formatters';

/**
 * Confirmación para cancelar un préstamo (desde la lista o desde el detalle): nombra al cliente, el saldo y las
 * cuotas que quedan sin cobrar.
 * @param {Object} props
 * @param {Object|null} props.prestamo - Préstamo a cancelar; `null` cierra el modal
 * @param {Function} props.onClose - Cierra sin cancelar
 * @param {Function} props.onConfirmar - Cancela el préstamo
 */
function CancelarPrestamoModal({ prestamo, onClose, onConfirmar }) {
  const cliente = prestamo ? `${prestamo.clienteNombre} ${prestamo.clienteApellido ?? ''}`.trim() : '';
  const cuotas = prestamo?.cuotasPendientes ?? 0;
  return (
    <Modal isOpen={!!prestamo} onClose={onClose} title={`¿Cancelar el préstamo de ${cliente}?`}>
      {prestamo && (
        <div className="space-y-2 text-cuerpo text-texto">
          <p>
            Debe {formatCurrency(prestamo.saldoRestante)} en {cuotas} {cuotas === 1 ? 'cuota' : 'cuotas'} sin cobrar.
          </p>
          <p className="text-apoyo text-texto-secundario">
            Las cuotas sin cobrar se cancelan y no se pueden cobrar después. Esto no se puede deshacer.
          </p>
        </div>
      )}
      <AccionesModal>
        <Button variant="secundario" onClick={onClose}>
          Volver
        </Button>
        <Button variant="peligro" onClick={onConfirmar}>
          Cancelar préstamo
        </Button>
      </AccionesModal>
    </Modal>
  );
}

export default CancelarPrestamoModal;
