import { useRef, useState } from 'react';
import { ImageUp, Trash2 } from 'lucide-react';
import Button from '../common/Button';
import Alerta from '../common/Alerta';
import MarcaPrestamista from '../common/MarcaPrestamista';
import { borrarLogo, subirLogo } from '../../api/configuracionApi';
import { useMarca } from '../../hooks/useMarca';
import { useAvisos } from '../../hooks/useAvisos';
import { mensajeDeError } from '../../utils/respuestas';

/** Lo mismo que acepta el backend (MarcaUseCase): se controla antes para no mandar un archivo que va a rechazar. */
const TIPOS = ['image/png', 'image/jpeg', 'image/webp'];
const MAXIMO_BYTES = 200 * 1024;

/**
 * Logo del prestamista en Configuración: vista previa de la marca, «Subir logo» (o «Cambiar logo») y «Quitar logo».
 * Se guarda al elegir el archivo, sin otro botón; sin logo, se ven las iniciales.
 */
function LogoDelNegocio() {
  const { marca, actualizarMarca } = useMarca();
  const { avisar } = useAvisos();
  const archivo = useRef(null);
  const [error, setError] = useState('');
  const [subiendo, setSubiendo] = useState(false);
  const [quitando, setQuitando] = useState(false);

  const guardar = async (accion, mensaje, setCargando) => {
    setError('');
    setCargando(true);
    try {
      const res = await accion();
      actualizarMarca(res.data.data);
      avisar(mensaje);
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo guardar el logo. Probá de nuevo.'));
    } finally {
      setCargando(false);
    }
  };

  const elegido = (e) => {
    const imagen = e.target.files?.[0];
    e.target.value = ''; // Elegir el mismo archivo otra vez también dispara el cambio.
    if (!imagen) return;
    if (!TIPOS.includes(imagen.type)) {
      setError('El logo tiene que ser una imagen PNG, JPG o WebP.');
      return;
    }
    if (imagen.size > MAXIMO_BYTES) {
      setError('El logo no puede superar los 200 KB. Probá con una imagen más chica.');
      return;
    }
    guardar(() => subirLogo(imagen), 'Guardaste el logo.', setSubiendo);
  };

  return (
    <section className="bg-superficie border border-borde rounded-tarjeta p-5 space-y-4" aria-labelledby="titulo-logo">
      <div>
        <h2 id="titulo-logo" className="text-seccion text-texto">
          Logo
        </h2>
        <p className="text-apoyo text-texto-secundario">
          PNG, JPG o WebP de hasta 200 KB. Se ve mejor cuadrado y sobre fondo blanco o transparente. Sin logo, se usan
          tus iniciales.
        </p>
      </div>
      {marca && <MarcaPrestamista nombre={marca.nombre} logo={marca.logo} tamano="grande" />}
      {error && <Alerta tipo="error">{error}</Alerta>}
      <input
        ref={archivo}
        type="file"
        accept={TIPOS.join(',')}
        onChange={elegido}
        className="hidden"
        aria-hidden="true"
        tabIndex={-1}
      />
      <div className="flex flex-wrap justify-end gap-2">
        {marca?.logo && (
          <Button
            variant="secundario"
            icono={Trash2}
            cargando={quitando}
            onClick={() => guardar(borrarLogo, 'Quitaste el logo.', setQuitando)}
          >
            Quitar logo
          </Button>
        )}
        <Button icono={ImageUp} cargando={subiendo} onClick={() => archivo.current?.click()}>
          {marca?.logo ? 'Cambiar logo' : 'Subir logo'}
        </Button>
      </div>
    </section>
  );
}

export default LogoDelNegocio;
