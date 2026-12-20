import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { CircleCheck, TriangleAlert, X } from 'lucide-react';
import { AvisosContext } from './avisosContextValue';
import { CLASES_DE_ESTADO } from '../theme/clasesDeEstado';
import Button from '../components/common/Button';

/** Cuánto queda visible un aviso. */
const DURACION_MS = 6000;

const ICONOS = { exito: CircleCheck, error: TriangleAlert };

/**
 * Un aviso: se cierra solo a los 6 s (no mientras el puntero o el foco están encima) o con la X.
 * @param {Object} props
 * @param {Object} props.aviso - `{ id, mensaje, tipo, accion }`
 * @param {Function} props.onCerrar - Quita el aviso
 */
function Aviso({ aviso, onCerrar }) {
  const [pausado, setPausado] = useState(false);
  const Icono = ICONOS[aviso.tipo];

  useEffect(() => {
    if (pausado) return undefined;
    const temporizador = setTimeout(onCerrar, DURACION_MS);
    return () => clearTimeout(temporizador);
  }, [pausado, onCerrar]);

  return (
    <div
      // Los errores se anuncian de inmediato (alert); el resto, por la región aria-live del contenedor.
      role={aviso.tipo === 'error' ? 'alert' : undefined}
      onMouseEnter={() => setPausado(true)}
      onMouseLeave={() => setPausado(false)}
      onFocus={() => setPausado(true)}
      onBlur={() => setPausado(false)}
      className={`pointer-events-auto flex items-start gap-3 w-full sm:w-96 pl-4 pr-1 py-1 rounded-tarjeta shadow-alta border border-borde ${CLASES_DE_ESTADO[aviso.tipo]}`}
    >
      <Icono size={20} className="mt-3 shrink-0" aria-hidden="true" />
      <p className="flex-1 py-2.5 text-apoyo font-medium">{aviso.mensaje}</p>
      {aviso.accion && (
        <Button
          variant="texto"
          size="sm"
          className="text-current underline"
          onClick={() => {
            aviso.accion.onClick();
            onCerrar();
          }}
        >
          {aviso.accion.etiqueta}
        </Button>
      )}
      <Button
        variant="texto"
        size="sm"
        icono={X}
        onClick={onCerrar}
        aria-label="Cerrar aviso"
        className="text-current"
      />
    </div>
  );
}

/**
 * Proveedor de los avisos flotantes. Se muestran abajo, sobre todo lo demás (también sobre un modal), y no
 * desplazan el contenido de la página.
 * @param {Object} props
 * @param {React.ReactNode} props.children - Componentes hijos
 */
export function AvisosProvider({ children }) {
  const [avisos, setAvisos] = useState([]);
  const siguienteId = useRef(0);

  const quitar = useCallback((id) => setAvisos((lista) => lista.filter((a) => a.id !== id)), []);

  const avisar = useCallback((mensaje, { tipo = 'exito', accion } = {}) => {
    siguienteId.current += 1;
    const id = siguienteId.current;
    setAvisos((lista) => [...lista.slice(-2), { id, mensaje, tipo, accion }]);
  }, []);

  const valor = useMemo(() => ({ avisar }), [avisar]);

  return (
    <AvisosContext.Provider value={valor}>
      {children}
      {/* Región permanente: un lector anuncia lo que se agrega; una región que aparece con el texto adentro se pierde. */}
      <div
        aria-live="polite"
        className="fixed inset-x-0 bottom-0 z-[60] flex flex-col items-center gap-2 p-4 pointer-events-none sm:items-end"
      >
        {avisos.map((aviso) => (
          <AvisoConCierre key={aviso.id} aviso={aviso} quitar={quitar} />
        ))}
      </div>
    </AvisosContext.Provider>
  );
}

/** Fija el `onCerrar` de cada aviso para que su temporizador no se reinicie cuando cambia la lista. */
function AvisoConCierre({ aviso, quitar }) {
  const onCerrar = useCallback(() => quitar(aviso.id), [quitar, aviso.id]);
  return <Aviso aviso={aviso} onCerrar={onCerrar} />;
}
