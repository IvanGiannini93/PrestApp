import Modal, { AccionesModal } from '../common/Modal';
import Button from '../common/Button';

/**
 * Confirmación para cancelar un préstamo (desde la lista o desde el detalle).
 * @param {Object} props
 * @param {boolean} props.isOpen - Si el modal está visible
 * @param {Function} props.onClose - Cierra sin cancelar
 * @param {Function} props.onConfirmar - Cancela el préstamo
 */
function CancelarPrestamoModal({ isOpen, onClose, onConfirmar }) {
  return (
    <Modal isOpen={isOpen} onClose={onClose} title="Cancelar Préstamo">
      <p className="text-texto-secundario mb-2">¿Estás seguro que querés cancelar este préstamo?</p>
      <p className="text-apoyo text-texto-secundario">
        Las cuotas pendientes se marcarán como canceladas. Esta acción no se puede deshacer.
      </p>
      <AccionesModal>
        <Button variant="secundario" onClick={onClose}>
          Volver
        </Button>
        <Button variant="peligro" onClick={onConfirmar}>
          Confirmar Cancelación
        </Button>
      </AccionesModal>
    </Modal>
  );
}

export default CancelarPrestamoModal;
