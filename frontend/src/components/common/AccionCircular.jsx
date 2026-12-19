const TONOS = {
  marca: {
    circulo: 'border-2 border-marca/40 group-hover:bg-marca-suave group-hover:border-marca',
    icono: 'text-marca',
  },
  info: { circulo: 'bg-info-fondo group-hover:bg-info/20', icono: 'text-info' },
  peligro: { circulo: 'bg-error-fondo group-hover:bg-peligro/20', icono: 'text-peligro' },
};

/**
 * Acción con ícono en un círculo y la etiqueta debajo (atajos de Inicio, Clientes y Préstamos; acciones por fila).
 * @param {Object} props
 * @param {import('lucide-react').LucideIcon} props.icono - Ícono de Lucide
 * @param {string} props.etiqueta - Texto debajo del círculo
 * @param {'marca'|'info'|'peligro'} props.tono - Color: contorno de marca (por defecto) o fondo de estado
 * @param {Function} props.onClick - Acción
 */
function AccionCircular({ icono: Icono, etiqueta, tono = 'marca', onClick }) {
  const { circulo, icono } = TONOS[tono];
  return (
    <button onClick={onClick} className="flex flex-col items-center gap-1 group">
      <div className={`w-12 h-12 rounded-full flex items-center justify-center transition-all ${circulo}`}>
        <Icono size={24} className={icono} aria-hidden="true" />
      </div>
      <span className="text-minimo text-texto-secundario">{etiqueta}</span>
    </button>
  );
}

export default AccionCircular;
