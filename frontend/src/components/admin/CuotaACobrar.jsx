import { MessageCircle } from 'lucide-react';
import Button from '../common/Button';
import { formatCurrency } from '../../utils/formatters';

/**
 * Fila de Inicio: a quién cobrarle, cuánto y por qué, con «Cobrar» y, si corresponde, WhatsApp.
 * @param {Object} props
 * @param {string} props.cliente - Nombre visible del cliente
 * @param {number|string} props.monto - Monto a cobrar
 * @param {string} props.detalle - Línea de apoyo («cuota 1 de 4», «10 días de atraso»)
 * @param {Function} props.onCobrar - Abre el cobro
 * @param {string} [props.etiquetaCobrar='Cobrar'] - Texto del botón (con varias cuotas atrasadas, cuál se cobra)
 * @param {boolean} [props.buscando] - Mientras se prepara el cobro
 * @param {string|null} [props.whatsapp] - Enlace de WhatsApp (solo atrasadas con teléfono)
 */
function CuotaACobrar({
  cliente,
  monto,
  detalle,
  onCobrar,
  etiquetaCobrar = 'Cobrar',
  buscando = false,
  whatsapp = null,
}) {
  return (
    <li className="px-5 py-4 space-y-3">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <p className="text-cuerpo font-medium text-texto truncate">{cliente}</p>
          <p className="text-apoyo text-texto-secundario first-letter:uppercase">{detalle}</p>
        </div>
        <p className="text-cuerpo font-semibold text-texto whitespace-nowrap">{formatCurrency(monto)}</p>
      </div>
      <div className="flex justify-end gap-2">
        {whatsapp && (
          <Button
            href={whatsapp}
            target="_blank"
            rel="noopener noreferrer"
            variant="secundario"
            size="sm"
            icono={MessageCircle}
          >
            WhatsApp
          </Button>
        )}
        <Button size="sm" onClick={onCobrar} cargando={buscando} aria-label={`${etiquetaCobrar} a ${cliente}`}>
          {etiquetaCobrar}
        </Button>
      </div>
    </li>
  );
}

export default CuotaACobrar;
