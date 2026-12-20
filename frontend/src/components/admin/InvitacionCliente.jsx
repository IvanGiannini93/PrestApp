import { useEffect, useState } from 'react';
import QRCode from 'qrcode';
import { Copy, MessageCircle, Printer, RefreshCw } from 'lucide-react';
import Button from '../common/Button';
import Input from '../common/Input';
import Modal, { AccionesModal } from '../common/Modal';
import { enlaceWhatsApp } from '../../utils/formatters';
import { generarInvitacion } from '../../api/clienteApi';
import Alerta from '../common/Alerta';
import { mensajeDeError } from '../../utils/respuestas';

/**
 * Fecha y hora local de un instante UTC del backend (`yyyy-MM-ddTHH:mm:ss`, sin zona).
 * @param {string} utc - Instante en UTC
 * @returns {string} Fecha y hora para mostrar
 */
function fechaHoraLocal(utc) {
  return new Date(`${utc}Z`).toLocaleString('es-AR', { dateStyle: 'short', timeStyle: 'short' });
}

/**
 * Invitación al portal de un cliente: enlace de un solo uso para mandar por WhatsApp (lo principal), mostrar como QR,
 * copiar o imprimir. Generar otro enlace anula el anterior, así que es secundario y pide confirmación. Si al cliente ya
 * se lo invitó (`acceso`), el primer enlace también avisa que el anterior deja de servir.
 * @param {Object} props
 * @param {Object} props.cliente - Cliente (`id`, `nombre`, `nombreCompleto`, `telefono`, `acceso`)
 */
function InvitacionCliente({ cliente }) {
  const [invitacion, setInvitacion] = useState(null);
  const [qr, setQr] = useState('');
  const [error, setError] = useState('');
  const [generando, setGenerando] = useState(false);
  const [copiado, setCopiado] = useState(false);
  const [confirmando, setConfirmando] = useState(false);

  useEffect(() => {
    setInvitacion(null);
    setQr('');
    setError('');
    setCopiado(false);
  }, [cliente]);

  const generar = async () => {
    setConfirmando(false);
    setGenerando(true);
    setError('');
    try {
      const response = await generarInvitacion(cliente.id);
      const datos = response.data.data;
      setQr(await QRCode.toDataURL(datos.url, { width: 240, margin: 1 }));
      setInvitacion(datos);
      setCopiado(false);
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo generar la invitación'));
    } finally {
      setGenerando(false);
    }
  };

  const copiar = async () => {
    try {
      await navigator.clipboard.writeText(invitacion.url);
      setCopiado(true);
    } catch {
      setError('No se pudo copiar: seleccioná el enlace y copialo a mano');
    }
  };

  const imprimir = () => {
    const ventana = window.open('', '_blank', 'width=420,height=560');
    if (!ventana) {
      setError('El navegador bloqueó la ventana de impresión');
      return;
    }
    const documento = ventana.document;
    documento.title = `Invitación de ${cliente.nombreCompleto}`;
    const contenedor = documento.createElement('div');
    contenedor.style.cssText = 'font-family: sans-serif; text-align: center; padding: 24px;';
    const titulo = documento.createElement('h2');
    titulo.textContent = cliente.nombreCompleto;
    const imagen = documento.createElement('img');
    imagen.src = qr;
    imagen.alt = 'QR de la invitación';
    const texto = documento.createElement('p');
    texto.textContent = `Escaneá el código para entrar por primera vez. Vence el ${fechaHoraLocal(invitacion.expiraEn)}.`;
    contenedor.append(titulo, imagen, texto);
    documento.body.append(contenedor);
    imagen.onload = () => ventana.print();
  };

  const mensaje = invitacion
    ? `Hola ${cliente.nombre || cliente.nombreCompleto}, te paso el enlace para entrar a ver tu préstamo: ${invitacion.url} (vence el ${fechaHoraLocal(invitacion.expiraEn)}).`
    : '';

  return (
    <section id="invitacion" className="bg-superficie border border-borde rounded-tarjeta p-5 space-y-3">
      <div>
        <h2 className="text-seccion text-texto">Invitación al portal</h2>
        <p className="text-apoyo text-texto-secundario">
          Un enlace de un solo uso para que el cliente elija su contraseña y vea su préstamo.
        </p>
      </div>

      {error && <Alerta tipo="error">{error}</Alerta>}

      {invitacion ? (
        <>
          <Button
            href={enlaceWhatsApp(cliente.telefono, mensaje, true)}
            target="_blank"
            rel="noopener noreferrer"
            icono={MessageCircle}
            size="lg"
            className="w-full"
          >
            Enviar por WhatsApp
          </Button>
          <div className="text-center space-y-2">
            <img src={qr} alt="QR de la invitación" className="mx-auto w-48 h-48" />
            <p className="text-minimo text-texto-secundario">
              Para mostrarlo en tu celular. Vence el {fechaHoraLocal(invitacion.expiraEn)}.
            </p>
            <Input
              readOnly
              value={invitacion.url}
              onFocus={(e) => e.target.select()}
              aria-label="Enlace de invitación"
            />
          </div>
          <div className="grid grid-cols-2 gap-2">
            <Button variant="secundario" icono={Copy} onClick={copiar}>
              {copiado ? 'Copiado' : 'Copiar enlace'}
            </Button>
            <Button variant="secundario" icono={Printer} onClick={imprimir}>
              Imprimir QR
            </Button>
          </div>
          <Button variant="texto" icono={RefreshCw} onClick={() => setConfirmando(true)} disabled={generando}>
            Generar otro enlace
          </Button>
        </>
      ) : (
        <>
          <Button onClick={generar} cargando={generando} className="w-full">
            Crear enlace de invitación
          </Button>
          {cliente.acceso !== 'SIN_INVITAR' && (
            <p className="text-minimo text-texto-secundario">
              Si ya le habías mandado uno, ese deja de servir y vale el nuevo.
            </p>
          )}
        </>
      )}

      <Modal isOpen={confirmando} onClose={() => setConfirmando(false)} title="¿Generar otro enlace?">
        <p className="text-cuerpo text-texto">
          El enlace que ya creaste deja de servir: si se lo mandaste a {cliente.nombre || cliente.nombreCompleto}, no va
          a poder entrar con ese.
        </p>
        <AccionesModal>
          <Button variant="secundario" onClick={() => setConfirmando(false)}>
            Volver
          </Button>
          <Button variant="peligro" onClick={generar}>
            Generar otro
          </Button>
        </AccionesModal>
      </Modal>
    </section>
  );
}

export default InvitacionCliente;
