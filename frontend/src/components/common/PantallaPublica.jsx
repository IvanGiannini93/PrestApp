import logoBanner from '../../resources/logos/logo.png';
import MarcaPrestamista, { ConTecnologiaDePrestApp } from './MarcaPrestamista';

/**
 * Marco de las pantallas sin sesión (login, recuperación, invitación, primer ingreso): tarjeta centrada con la marca y un
 * título. Con `marca`, el prestamista va arriba (iniciales y nombre) y PrestApp queda chico al pie; sin ella (panel de
 * la plataforma o prestamista desconocido), el logo de PrestApp.
 * @param {Object} props
 * @param {React.ReactNode} props.titulo - Título debajo de la marca
 * @param {string} [props.marca] - Nombre del prestamista
 * @param {string} [props.logo] - URL de su logo
 * @param {React.ReactNode} props.children - Contenido de la tarjeta
 */
function PantallaPublica({ titulo, marca, logo, children }) {
  return (
    <div className="min-h-screen flex flex-col items-center justify-center gap-4 bg-fondo px-4 py-8">
      <div className="max-w-sm w-full p-8 bg-superficie rounded-tarjeta shadow-alta">
        <div className="text-center mb-6">
          {marca ? (
            <div className="mb-4">
              <MarcaPrestamista nombre={marca} logo={logo} tamano="grande" apilada />
            </div>
          ) : (
            <img src={logoBanner} alt="PrestApp" className="w-32 mx-auto mb-2" />
          )}
          {titulo && (
            <h1 className={marca ? 'text-cuerpo text-texto-secundario' : 'text-seccion text-texto'}>{titulo}</h1>
          )}
        </div>
        {children}
      </div>
      {marca && <ConTecnologiaDePrestApp />}
    </div>
  );
}

export default PantallaPublica;
