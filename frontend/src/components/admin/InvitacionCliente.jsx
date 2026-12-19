import { useEffect, useState } from 'react';
import QRCode from 'qrcode';
import Button from '../common/Button';
import Input from '../common/Input';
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
 * Invitación al portal de un cliente: enlace de un solo uso y su QR, para mandar, mostrar o imprimir.
 * @param {Object} props
 * @param {Object} props.cliente - Cliente (`id`, `nombreCompleto`)
 */
function InvitacionCliente({ cliente }) {
  const [invitacion, setInvitacion] = useState(null);
  const [qr, setQr] = useState('');
  const [error, setError] = useState('');
  const [generando, setGenerando] = useState(false);
  const [copiado, setCopiado] = useState(false);

  useEffect(() => {
    setInvitacion(null);
    setQr('');
    setError('');
    setCopiado(false);
  }, [cliente]);

  const generar = async () => {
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

  return (
    <section id="invitacion" className="bg-superficie border border-borde rounded-tarjeta p-5">
      <h2 className="text-seccion text-texto mb-1">Invitación al portal</h2>
      <p className="text-apoyo text-texto-secundario mb-3">
        Un enlace de un solo uso para que el cliente elija su contraseña y entre. Generar uno nuevo anula el anterior.
      </p>

      {error && (
        <Alerta tipo="error" className="mb-3">
          {error}
        </Alerta>
      )}

      {invitacion && (
        <div className="text-center space-y-2 mb-3">
          <img src={qr} alt="QR de la invitación" className="mx-auto w-48 h-48" />
          <Input readOnly value={invitacion.url} onFocus={(e) => e.target.select()} aria-label="Enlace de invitación" />
          <p className="text-minimo text-texto-secundario">Vence el {fechaHoraLocal(invitacion.expiraEn)}</p>
          <div className="flex gap-2 justify-center">
            <Button type="button" variant="secundario" onClick={copiar}>
              {copiado ? 'Copiado' : 'Copiar enlace'}
            </Button>
            <Button type="button" variant="secundario" onClick={imprimir}>
              Imprimir QR
            </Button>
          </div>
        </div>
      )}

      <Button type="button" onClick={generar} disabled={generando} className="w-full">
        {generando ? 'Generando…' : invitacion ? 'Generar otro enlace' : 'Generar enlace y QR'}
      </Button>
    </section>
  );
}

export default InvitacionCliente;
