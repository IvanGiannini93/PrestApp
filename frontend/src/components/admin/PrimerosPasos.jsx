import { ChevronRight, CircleCheck } from 'lucide-react';

/**
 * Bienvenida de un prestamista nuevo: tres pasos que se marcan solos a medida que se hacen.
 * @param {Object} props
 * @param {string} props.prestamista - Nombre del prestamista
 * @param {Array<{ titulo: string, texto: string, hecho: boolean, onClick: Function }>} props.pasos - Pasos en orden
 */
function PrimerosPasos({ prestamista, pasos }) {
  return (
    <section className="bg-superficie border border-borde rounded-tarjeta">
      <div className="px-5 pt-5 pb-3">
        <p className="text-apoyo text-texto-secundario">Te damos la bienvenida a</p>
        <h2 className="text-titulo text-texto">{prestamista}</h2>
        <p className="text-apoyo text-texto-secundario mt-1">Tres pasos para dar tu primer préstamo:</p>
      </div>
      <ol className="divide-y divide-borde border-t border-borde">
        {pasos.map((paso, i) => (
          <li key={paso.titulo}>
            <button
              type="button"
              onClick={paso.onClick}
              className="flex w-full items-center gap-4 px-5 py-4 text-left hover:bg-fondo-suave focus-visible:outline focus-visible:outline-2 focus-visible:outline-foco"
            >
              {paso.hecho ? (
                <CircleCheck size={28} className="shrink-0 text-exito" aria-hidden="true" />
              ) : (
                <span
                  className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-marca-suave text-apoyo font-semibold text-marca-fuerte"
                  aria-hidden="true"
                >
                  {i + 1}
                </span>
              )}
              <span className="flex-1">
                <span
                  className={`block text-cuerpo ${paso.hecho ? 'text-texto-secundario line-through' : 'text-texto'}`}
                >
                  {paso.titulo}
                  {paso.hecho && <span className="sr-only"> (hecho)</span>}
                </span>
                <span className="block text-apoyo text-texto-secundario">{paso.texto}</span>
              </span>
              <ChevronRight size={20} className="shrink-0 text-texto-secundario" aria-hidden="true" />
            </button>
          </li>
        ))}
      </ol>
    </section>
  );
}

export default PrimerosPasos;
