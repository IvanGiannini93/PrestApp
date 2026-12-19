import { useEffect, useState } from 'react';

/** Espera antes de mostrar el esqueleto: las cargas rápidas no parpadean. */
const RETRASO_MS = 300;

/**
 * Marcador de carga: bloques grises con el tamaño aproximado de lo que viene. Aparece recién a los 300 ms.
 * @param {Object} props
 * @param {number} props.filas - Cantidad de bloques
 * @param {string} props.alto - Clase de alto de cada bloque (`h-12` filas, `h-24` tarjetas)
 * @param {string} props.className - Disposición de los bloques (por defecto, uno debajo del otro)
 */
function Esqueleto({ filas = 3, alto = 'h-12', className = 'space-y-3' }) {
  const [visible, setVisible] = useState(false);

  useEffect(() => {
    const temporizador = setTimeout(() => setVisible(true), RETRASO_MS);
    return () => clearTimeout(temporizador);
  }, []);

  return (
    <div role="status" aria-busy="true" className={className}>
      <span className="sr-only">Cargando…</span>
      {visible &&
        Array.from({ length: filas }, (_, i) => (
          <div key={i} className={`${alto} rounded-campo bg-fondo-suave animate-pulse`} aria-hidden="true" />
        ))}
    </div>
  );
}

export default Esqueleto;
