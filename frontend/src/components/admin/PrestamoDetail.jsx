import { useEffect, useState } from 'react';
import { ArrowLeft, Ban, ChevronDown, MessageCircle, Phone } from 'lucide-react';
import CuotaList from './CuotaList';
import PagoHistorial from './PagoHistorial';
import CobrarCuotaModal from './CobrarCuotaModal';
import CancelarPrestamoModal from './CancelarPrestamoModal';
import StatusBadge from '../common/StatusBadge';
import MenuAcciones from '../common/MenuAcciones';
import Modal, { AccionesModal } from '../common/Modal';
import Button from '../common/Button';
import Alerta from '../common/Alerta';
import Input from '../common/Input';
import { getPagosPrestamo } from '../../api/pagoApi';
import { diasHasta, enlaceWhatsApp, formatCurrency, formatDate } from '../../utils/formatters';
import { mensajeDeError } from '../../utils/respuestas';

/**
 * Sección plegable del detalle.
 * @param {Object} props
 * @param {string} props.titulo - Lo que se ve plegado
 * @param {React.ReactNode} props.children - Contenido
 */
function Plegable({ titulo, children }) {
  return (
    <details className="group bg-superficie border border-borde rounded-tarjeta overflow-hidden">
      <summary className="flex items-center justify-between gap-3 px-5 min-h-14 cursor-pointer list-none text-cuerpo text-texto">
        {titulo}
        <ChevronDown size={20} className="transition-transform group-open:rotate-180" aria-hidden="true" />
      </summary>
      <div className="border-t border-borde">{children}</div>
    </details>
  );
}

/**
 * Detalle de un préstamo: quién debe, cómo contactarlo, cuánto debe, sus cuotas con «Cobrar» en la que toca y, plegados,
 * el historial de pagos y los datos secundarios. Cancelar va en el menú (⋮).
 * @param {Object} props
 * @param {Object} props.prestamo - Préstamo con cuotas y `cliente` (`razonSocial`, `telefono`)
 * @param {Function} props.onCobrado - Después de cobrar una cuota (para recargar)
 * @param {Function} props.onAnular - `(pagoId, motivo) => Promise`; si falla, el error se muestra en el modal
 * @param {Function} props.onCancelar - Callback al cancelar el préstamo
 * @param {Function} props.onBack - Callback para volver
 */
function PrestamoDetail({ prestamo, onCobrado, onAnular, onCancelar, onBack }) {
  const [cancelando, setCancelando] = useState(false);
  const [pagos, setPagos] = useState([]);
  const [cuotaAPagar, setCuotaAPagar] = useState(null);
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

  const vigente = prestamo.estado !== 'COMPLETADO' && prestamo.estado !== 'CANCELADO';
  const pagosVigentes = Object.fromEntries(pagos.filter((p) => !p.anulado).map((p) => [p.cuotaId, p]));
  const cliente = `${prestamo.clienteNombre} ${prestamo.clienteApellido ?? ''}`.trim();
  const telefono = prestamo.cliente?.telefono;
  // Las fechas yyyy-MM-dd se ordenan bien como texto.
  const masVieja = prestamo.cuotas
    ?.filter((c) => c.estado === 'EN_MORA')
    .map((c) => c.fechaVencimiento)
    .sort()[0];
  const diasAtraso = masVieja ? -diasHasta(masVieja) : 0;

  const abrirAnulacion = (pago) => {
    setPagoAAnular(pago);
    setMotivo('');
    setErrorModal('');
  };

  const anular = async () => {
    setEnviando(true);
    setErrorModal('');
    try {
      await onAnular(pagoAAnular.id, motivo.trim());
      setPagoAAnular(null);
    } catch (err) {
      setErrorModal(mensajeDeError(err, 'No se pudo anular el pago'));
    } finally {
      setEnviando(false);
    }
  };

  return (
    <div className="max-w-3xl space-y-4">
      <div className="flex items-center justify-between">
        <Button variant="texto" icono={ArrowLeft} onClick={onBack} className="-ml-4">
          Préstamos
        </Button>
        {vigente && (
          <MenuAcciones
            etiqueta={`Más acciones para el préstamo de ${cliente}`}
            opciones={[
              { etiqueta: 'Cancelar préstamo', icono: Ban, peligro: true, onClick: () => setCancelando(true) },
            ]}
          />
        )}
      </div>

      <section className="bg-superficie border border-borde rounded-tarjeta p-5 space-y-4">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div className="min-w-0">
            <h1 className="text-titulo text-texto">{cliente}</h1>
            {prestamo.cliente?.razonSocial && (
              <p className="text-apoyo text-texto-secundario">{prestamo.cliente.razonSocial}</p>
            )}
          </div>
          {diasAtraso > 0 ? (
            <span className="inline-flex items-center rounded-full bg-error-fondo px-3 py-1 text-apoyo font-medium text-error">
              {diasAtraso} {diasAtraso === 1 ? 'día' : 'días'} de atraso
            </span>
          ) : (
            <StatusBadge status={prestamo.estado} />
          )}
        </div>

        {telefono && (
          <div className="grid grid-cols-2 gap-2">
            <Button variant="secundario" icono={Phone} href={`tel:${telefono.replace(/[^\d+]/g, '')}`}>
              Llamar
            </Button>
            <Button
              variant="secundario"
              icono={MessageCircle}
              href={enlaceWhatsApp(telefono, `Hola ${prestamo.clienteNombre}, te escribo por tu préstamo.`)}
              target="_blank"
              rel="noopener noreferrer"
            >
              WhatsApp
            </Button>
          </div>
        )}

        <dl className="flex justify-between gap-3 border-t border-borde pt-4">
          <div>
            <dt className="text-minimo uppercase tracking-wider text-texto-secundario">Debe</dt>
            <dd className="text-cuerpo font-semibold text-texto sm:text-seccion">
              {formatCurrency(prestamo.saldoRestante)}
            </dd>
          </div>
          <div>
            <dt className="text-minimo uppercase tracking-wider text-texto-secundario">Pagó</dt>
            <dd className="text-cuerpo font-semibold text-texto sm:text-seccion">
              {prestamo.cuotasPagadas} de {prestamo.totalCuotas}
            </dd>
          </div>
          <div>
            <dt className="text-minimo uppercase tracking-wider text-texto-secundario">Prestado</dt>
            <dd className="text-cuerpo font-semibold text-texto sm:text-seccion">{formatCurrency(prestamo.monto)}</dd>
          </div>
        </dl>
      </section>

      {prestamo.cuotas && (
        <CuotaList
          cuotas={prestamo.cuotas}
          onPagar={vigente ? setCuotaAPagar : null}
          pagosVigentes={pagosVigentes}
          onAnular={prestamo.estado !== 'CANCELADO' ? abrirAnulacion : null}
        />
      )}

      <Plegable titulo={`Historial de pagos (${pagos.length})`}>
        <PagoHistorial pagos={pagos} />
      </Plegable>

      <Plegable titulo="Más datos del préstamo">
        <dl className="divide-y divide-borde text-apoyo">
          {[
            ['Tasa', `${prestamo.tasaInteres}%`],
            ['Primer cobro', formatDate(prestamo.fechaInicio)],
            ['Creado', formatDate(prestamo.createdAt)],
            ['Préstamo', `#${prestamo.id}`],
          ].map(([dato, valor]) => (
            <div key={dato} className="flex justify-between gap-3 px-5 py-3">
              <dt className="text-texto-secundario">{dato}</dt>
              <dd className="text-texto">{valor}</dd>
            </div>
          ))}
        </dl>
      </Plegable>

      <CobrarCuotaModal
        cuota={cuotaAPagar}
        prestamo={prestamo}
        onClose={() => setCuotaAPagar(null)}
        onCobrado={() => {
          setCuotaAPagar(null);
          onCobrado();
        }}
      />

      <Modal
        isOpen={!!pagoAAnular}
        onClose={() => setPagoAAnular(null)}
        title={`Anular pago de la cuota ${pagoAAnular?.numeroCuota ?? ''}`}
      >
        <p className="text-apoyo text-texto-secundario mb-4">
          La cuota vuelve a quedar pendiente (o en mora, si ya venció) y el monto vuelve al saldo del préstamo.
        </p>
        <Input
          as="textarea"
          label="Motivo"
          id="motivo"
          value={motivo}
          onChange={(e) => setMotivo(e.target.value)}
          maxLength={255}
          rows={3}
          className="mb-4"
        />
        {errorModal && (
          <Alerta tipo="error" className="mb-4">
            {errorModal}
          </Alerta>
        )}
        <AccionesModal>
          <Button variant="secundario" onClick={() => setPagoAAnular(null)} disabled={enviando}>
            Volver
          </Button>
          <Button variant="peligro" onClick={anular} disabled={enviando || !motivo.trim()}>
            {enviando ? 'Anulando...' : 'Anular pago'}
          </Button>
        </AccionesModal>
      </Modal>

      <CancelarPrestamoModal
        prestamo={cancelando ? prestamo : null}
        onClose={() => setCancelando(false)}
        onConfirmar={() => {
          setCancelando(false);
          onCancelar && onCancelar(prestamo.id);
        }}
      />
    </div>
  );
}

export default PrestamoDetail;
