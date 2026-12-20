import { iniciales } from '../../utils/formatters';

/** Tamaños: cuadro de las iniciales y texto del nombre. */
const TAMANOS = {
  chica: { cuadro: 'h-9 w-9 text-apoyo', nombre: 'text-cuerpo font-semibold' },
  grande: { cuadro: 'h-14 w-14 text-seccion', nombre: 'text-seccion' },
};

/**
 * Marca provisoria del prestamista: sus iniciales sobre el color de marca y su nombre. La marca completa (color y logo
 * propios) llega con B1/B2 en v2.2.0.
 * @param {Object} props
 * @param {string} props.nombre - Nombre del prestamista
 * @param {'chica'|'grande'} [props.tamano] - Chica en encabezados; grande en el login y la barra lateral
 * @param {boolean} [props.apilada] - Iniciales arriba y nombre abajo, centrados (si no, en fila)
 */
function MarcaPrestamista({ nombre, tamano = 'chica', apilada = false }) {
  const t = TAMANOS[tamano];
  return (
    <div className={apilada ? 'flex flex-col items-center gap-2 text-center' : 'flex min-w-0 items-center gap-3'}>
      <span
        className={`${t.cuadro} flex shrink-0 items-center justify-center rounded-tarjeta bg-marca font-bold text-sobre-marca`}
        aria-hidden="true"
      >
        {iniciales(nombre)}
      </span>
      <span className={`${t.nombre} min-w-0 leading-tight text-texto ${apilada ? '' : 'truncate'}`}>{nombre}</span>
    </div>
  );
}

/** Firma chica de la plataforma, al pie: el prestamista es la marca principal. */
export const ConTecnologiaDePrestApp = ({ className = '' }) => (
  <p className={`text-minimo text-texto-secundario ${className}`}>Con tecnología de PrestApp</p>
);

export default MarcaPrestamista;
