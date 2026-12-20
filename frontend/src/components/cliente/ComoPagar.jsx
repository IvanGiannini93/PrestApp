import { useState } from 'react';
import { Copy, MessageCircle, Phone } from 'lucide-react';
import { useCarga } from '../../hooks/useCarga';
import { getMiPrestamista } from '../../api/portalApi';
import { enlaceWhatsApp } from '../../utils/formatters';
import Button from '../common/Button';
import Alerta from '../common/Alerta';

/** Contacto del prestamista (`{ nombre, telefono, aliasPago }`). */
const cargarContacto = async () => (await getMiPrestamista()).data.data;

/**
 * «Cómo pagar»: el alias del prestamista para transferirle (con Copiar) y cómo escribirle o llamarlo. Si no cargó
 * ninguno de los dos, o no se pudo leer, no se muestra (no es lo principal de la pantalla).
 */
function ComoPagar() {
  const { datos: contacto } = useCarga(cargarContacto, 'No se pudo cargar cómo pagar');
  const [copiado, setCopiado] = useState(false);
  const [error, setError] = useState('');

  if (!contacto || (!contacto.aliasPago && !contacto.telefono)) return null;

  const copiar = async () => {
    try {
      await navigator.clipboard.writeText(contacto.aliasPago);
      setCopiado(true);
      setError('');
    } catch {
      setError('No se pudo copiar: seleccioná el alias y copialo a mano');
    }
  };

  return (
    <section className="bg-superficie border border-borde rounded-tarjeta p-5 space-y-3" aria-labelledby="como-pagar">
      <h2 id="como-pagar" className="text-seccion text-texto">
        Cómo pagar
      </h2>
      {contacto.aliasPago && (
        <div className="flex items-center justify-between gap-3">
          <div className="min-w-0">
            <p className="text-minimo uppercase tracking-wider text-texto-secundario">Alias para transferir</p>
            <p className="text-cuerpo font-medium text-texto break-words select-all">{contacto.aliasPago}</p>
          </div>
          <Button variant="secundario" icono={Copy} onClick={copiar}>
            {copiado ? 'Copiado' : 'Copiar'}
          </Button>
        </div>
      )}
      {error && <Alerta tipo="error">{error}</Alerta>}
      {contacto.telefono && (
        <>
          <p className="text-apoyo text-texto-secundario">
            {contacto.aliasPago
              ? `Después de transferir, mandale el comprobante a ${contacto.nombre}.`
              : `Para pagar o consultar, escribile a ${contacto.nombre}.`}
          </p>
          <div className="grid grid-cols-2 gap-2">
            <Button
              variant="secundario"
              icono={MessageCircle}
              href={enlaceWhatsApp(contacto.telefono, 'Hola, te escribo por mi préstamo')}
              target="_blank"
              rel="noopener noreferrer"
            >
              WhatsApp
            </Button>
            <Button variant="secundario" icono={Phone} href={`tel:${contacto.telefono.replace(/[^\d+]/g, '')}`}>
              Llamar
            </Button>
          </div>
        </>
      )}
    </section>
  );
}

export default ComoPagar;
