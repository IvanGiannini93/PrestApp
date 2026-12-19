import Esqueleto from './Esqueleto';
import EstadoError from './EstadoError';

/**
 * Elige qué mostrar de algo que se carga: el error (con «Reintentar»), el esqueleto mientras carga, el estado vacío
 * o el contenido. Así ninguna pantalla muestra «No hay…» mientras carga, ni ceros cuando falló.
 * @param {Object} props
 * @param {boolean} props.cargando - Si está cargando
 * @param {string|null} props.error - Mensaje de error de la carga
 * @param {Function} props.onReintentar - Vuelve a cargar
 * @param {boolean} props.vacio - Si cargó y no hay datos
 * @param {React.ReactNode} props.estadoVacio - Qué mostrar si está vacío (un `EstadoVacio`)
 * @param {React.ReactNode} props.esqueleto - Marcador de carga (por defecto, tres filas)
 * @param {React.ReactNode} props.children - El contenido
 */
function Contenido({ cargando, error, onReintentar, vacio = false, estadoVacio = null, esqueleto, children }) {
  if (error) return <EstadoError mensaje={error} onReintentar={onReintentar} />;
  if (cargando) return esqueleto ?? <Esqueleto />;
  if (vacio) return estadoVacio;
  return children;
}

export default Contenido;
