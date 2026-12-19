import Button from './Button';

/**
 * Lista o pantalla sin datos: explica por qué y ofrece el siguiente paso.
 * @param {Object} props
 * @param {import('lucide-react').LucideIcon} props.icono - Ícono de Lucide
 * @param {string} props.titulo - Qué pasa («Todavía no cargaste clientes»)
 * @param {string} props.texto - Qué hacer o por qué (opcional)
 * @param {{ etiqueta: string, onClick: Function, icono?: import('lucide-react').LucideIcon }} props.accion - Siguiente paso
 */
function EstadoVacio({ icono: Icono, titulo, texto, accion }) {
  return (
    <div className="flex flex-col items-center text-center gap-2 py-10 px-4">
      {Icono && (
        <div className="w-12 h-12 mb-1 rounded-full bg-fondo-suave flex items-center justify-center">
          <Icono size={24} className="text-texto-secundario" aria-hidden="true" />
        </div>
      )}
      <p className="text-cuerpo font-medium text-texto">{titulo}</p>
      {texto && <p className="text-apoyo text-texto-secundario max-w-sm">{texto}</p>}
      {accion && (
        <Button icono={accion.icono} onClick={accion.onClick} className="mt-2">
          {accion.etiqueta}
        </Button>
      )}
    </div>
  );
}

export default EstadoVacio;
