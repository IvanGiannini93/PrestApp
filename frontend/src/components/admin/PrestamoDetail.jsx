import { useEffect, useState } from 'react';
import CuotaList from './CuotaList';
import PagoHistorial from './PagoHistorial';
import StatusBadge from '../common/StatusBadge';
import Modal from '../common/Modal';
import Button from '../common/Button';
import { MEDIOS_PAGO, getPagosPrestamo } from '../../api/pagoApi';
import { formatCurrency, formatDate } from '../../utils/formatters';
import { mensajeDeError } from '../../utils/respuestas';
import { ArrowLeft } from 'lucide-react';

/**
 * Detalle de un préstamo con sus cuotas y el historial de pagos.
 * @param {Object} props
 * @param {Object} props.prestamo - Datos del préstamo
 * @param {Function} props.onPagar - `(cuotaId, medioPago) => Promise`; si falla, el error se muestra en el modal
 * @param {Function} props.onAnular - `(pagoId, motivo) => Promise`; si falla, el error se muestra en el modal
 * @param {Function} props.onCancelar - Callback al cancelar el préstamo
 * @param {Function} props.onBack - Callback para volver
 */
function PrestamoDetail({ prestamo, onPagar, onAnular, onCancelar, onBack }) {
  const [showCancelModal, setShowCancelModal] = useState(false);
  const [pagos, setPagos] = useState([]);
  const [cuotaAPagar, setCuotaAPagar] = useState(null);
  const [medioPago, setMedioPago] = useState('EFECTIVO');
  const [pagoAAnular, setPagoAAnular] = useState(null);
  const [motivo, setMotivo] = useState('');
  const [enviando, setEnviando] = useState(false);
  const [errorModal, setErrorModal] = useState('');

  useEffect(() => {
    if (!prestamo) return;
    getPagosPrestamo(prestamo.id)
      .then((res) => setPagos(res.data.data))
      .catch(() => setPagos([]));
  }, [prestamo]);

  if (!prestamo) return null;

  const canCancel = prestamo.estado !== 'COMPLETADO' && prestamo.estado !== 'CANCELADO';
  const pagosVigentes = Object.fromEntries(pagos.filter((p) => !p.anulado).map((p) => [p.cuotaId, p]));

  const abrirPago = (cuota) => {
    setCuotaAPagar(cuota);
    setMedioPago('EFECTIVO');
    setErrorModal('');
  };

  const abrirAnulacion = (pago) => {
    setPagoAAnular(pago);
    setMotivo('');
    setErrorModal('');
  };

  const cerrarModales = () => {
    setCuotaAPagar(null);
    setPagoAAnular(null);
    setErrorModal('');
  };

  const ejecutar = async (accion) => {
    setEnviando(true);
    setErrorModal('');
    try {
      await accion();
      cerrarModales();
    } catch (err) {
      setErrorModal(mensajeDeError(err, 'No se pudo completar la operación'));
    } finally {
      setEnviando(false);
    }
  };

  return (
    <div>
      <button onClick={onBack} className="inline-flex items-center gap-1 text-marca hover:underline mb-4">
        <ArrowLeft size={20} aria-hidden="true" />
        Volver a la lista
      </button>

      <div className="bg-white rounded-lg shadow p-6 mb-6">
        <div className="flex justify-between items-start">
          <div>
            <h3 className="text-xl font-bold text-texto">{prestamo.clienteNombre}</h3>
            <p className="text-texto-secundario">Préstamo #{prestamo.id}</p>
          </div>
          <StatusBadge status={prestamo.estado} />
        </div>

        <div className="grid grid-cols-3 md:grid-cols-5 gap-4 mt-4">
          <div>
            <p className="text-sm text-texto-secundario">Monto</p>
            <p className="font-semibold">{formatCurrency(prestamo.monto)}</p>
          </div>
          <div>
            <p className="text-sm text-texto-secundario">Saldo Restante</p>
            <p className="font-semibold">{formatCurrency(prestamo.saldoRestante)}</p>
          </div>
          <div>
            <p className="text-sm text-texto-secundario">Tasa</p>
            <p className="font-semibold">{prestamo.tasaInteres}%</p>
          </div>
          <div>
            <p className="text-sm text-texto-secundario">Primer cobro</p>
            <p className="font-semibold">{formatDate(prestamo.fechaInicio)}</p>
          </div>
          <div>
            <p className="text-sm text-texto-secundario">Creado</p>
            <p className="font-semibold">{formatDate(prestamo.createdAt)}</p>
          </div>
        </div>

        <div className="mt-4 flex gap-4 text-sm">
          <span className="text-green-600">Pagadas: {prestamo.cuotasPagadas}</span>
          <span className="text-yellow-600">Pendientes: {prestamo.cuotasPendientes}</span>
          <span className="text-texto-secundario">Total: {prestamo.totalCuotas}</span>
        </div>
      </div>

      {prestamo.cuotas && (
        <CuotaList
          cuotas={prestamo.cuotas}
          onPagar={canCancel ? abrirPago : null}
          pagosVigentes={pagosVigentes}
          onAnular={prestamo.estado !== 'CANCELADO' ? abrirAnulacion : null}
        />
      )}

      <PagoHistorial pagos={pagos} />

      {/* Botón cancelar */}
      {canCancel && (
        <div className="mt-6">
          <Button variant="danger" onClick={() => setShowCancelModal(true)}>
            Cancelar Préstamo
          </Button>
        </div>
      )}

      {/* Modal de pago */}
      <Modal isOpen={!!cuotaAPagar} onClose={cerrarModales} title={`Pagar cuota #${cuotaAPagar?.numeroCuota ?? ''}`}>
        <p className="text-texto-secundario mb-4">
          Monto: <span className="font-semibold">{formatCurrency(cuotaAPagar?.monto)}</span>
        </p>
        <label htmlFor="medioPago" className="block text-sm font-medium text-texto mb-1">
          Medio de pago
        </label>
        <select
          id="medioPago"
          value={medioPago}
          onChange={(e) => setMedioPago(e.target.value)}
          className="w-full px-3 py-2 border border-gray-300 rounded-md mb-4"
        >
          {MEDIOS_PAGO.map((m) => (
            <option key={m.value} value={m.value}>
              {m.label}
            </option>
          ))}
        </select>
        {errorModal && <p className="text-sm text-red-600 mb-4">{errorModal}</p>}
        <div className="flex gap-3 justify-end">
          <Button variant="secondary" onClick={cerrarModales} disabled={enviando}>
            Volver
          </Button>
          <Button onClick={() => ejecutar(() => onPagar(cuotaAPagar.id, medioPago))} disabled={enviando}>
            {enviando ? 'Registrando...' : 'Registrar pago'}
          </Button>
        </div>
      </Modal>

      {/* Modal de anulación */}
      <Modal
        isOpen={!!pagoAAnular}
        onClose={cerrarModales}
        title={`Anular pago de la cuota #${pagoAAnular?.numeroCuota ?? ''}`}
      >
        <p className="text-sm text-texto-secundario mb-4">
          La cuota vuelve a quedar pendiente (o en mora, si ya venció) y el monto vuelve al saldo del préstamo.
        </p>
        <label htmlFor="motivo" className="block text-sm font-medium text-texto mb-1">
          Motivo
        </label>
        <textarea
          id="motivo"
          value={motivo}
          onChange={(e) => setMotivo(e.target.value)}
          maxLength={255}
          rows={3}
          className="w-full px-3 py-2 border border-gray-300 rounded-md mb-4"
        />
        {errorModal && <p className="text-sm text-red-600 mb-4">{errorModal}</p>}
        <div className="flex gap-3 justify-end">
          <Button variant="secondary" onClick={cerrarModales} disabled={enviando}>
            Volver
          </Button>
          <Button
            variant="danger"
            onClick={() => ejecutar(() => onAnular(pagoAAnular.id, motivo.trim()))}
            disabled={enviando || !motivo.trim()}
          >
            {enviando ? 'Anulando...' : 'Anular pago'}
          </Button>
        </div>
      </Modal>

      {/* Modal de confirmación de cancelación */}
      <Modal isOpen={showCancelModal} onClose={() => setShowCancelModal(false)} title="Cancelar Préstamo">
        <p className="text-texto-secundario mb-2">¿Estás seguro que querés cancelar este préstamo?</p>
        <p className="text-sm text-texto-secundario mb-6">
          Las cuotas pendientes se marcarán como canceladas. Esta acción no se puede deshacer.
        </p>
        <div className="flex gap-3 justify-end">
          <Button variant="secondary" onClick={() => setShowCancelModal(false)}>
            Volver
          </Button>
          <Button
            variant="danger"
            onClick={() => {
              setShowCancelModal(false);
              onCancelar && onCancelar(prestamo.id);
            }}
          >
            Confirmar Cancelación
          </Button>
        </div>
      </Modal>
    </div>
  );
}

export default PrestamoDetail;
