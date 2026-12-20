import { LoaderCircle } from 'lucide-react';

const VARIANTES = {
  principal: 'bg-marca hover:bg-marca-fuerte text-sobre-marca',
  secundario: 'bg-superficie border border-borde-campo hover:bg-fondo-suave text-texto',
  texto: 'text-marca hover:bg-marca-suave',
  textoPeligro: 'text-peligro hover:bg-error-fondo',
  peligro: 'bg-peligro hover:bg-peligro-fuerte text-sobre-marca',
};

/** Todos miden al menos 44 px de alto (alto de toque mínimo); la acción principal de una pantalla, 48. */
const TAMANOS = {
  sm: 'min-h-11 px-3 text-apoyo gap-1.5',
  md: 'min-h-11 px-4 text-cuerpo gap-2',
  lg: 'min-h-12 px-6 text-cuerpo gap-2',
};

/**
 * Botón con variantes. Un solo `principal` por vista; `peligro` solo para acciones irreversibles.
 * @param {Object} props
 * @param {'principal'|'secundario'|'texto'|'textoPeligro'|'peligro'} props.variant - Variante visual
 * @param {'sm'|'md'|'lg'} props.size - Tamaño
 * @param {import('lucide-react').LucideIcon} props.icono - Ícono de Lucide antes del texto (opcional)
 * @param {boolean} props.cargando - Muestra un indicador, ignora los clics y marca `aria-busy` y `aria-disabled`. No usa
 *   `disabled`: un botón deshabilitado pierde el foco, y quien usa teclado o lector quedaría en ningún lado (y un modal
 *   que se abre al terminar no sabría adónde devolverlo)
 * @param {boolean} props.disabled - Estado deshabilitado
 * @param {string} [props.href] - Si viene, es un enlace (`<a>`) con el aspecto de un botón
 * @param {string} props.className - Clases adicionales
 * @param {React.ReactNode} props.children - Contenido del botón
 */
function Button({
  variant = 'principal',
  size = 'md',
  icono: Icono,
  cargando = false,
  disabled = false,
  type = 'button',
  className = '',
  children,
  ...props
}) {
  const tamanoIcono = size === 'sm' ? 16 : 20;
  const clases = `inline-flex items-center justify-center font-medium rounded-campo transition-colors disabled:opacity-50 disabled:cursor-not-allowed aria-busy:cursor-wait ${VARIANTES[variant]} ${TAMANOS[size]} ${className}`;
  const contenido = (
    <>
      {cargando ? (
        <LoaderCircle size={tamanoIcono} className="animate-spin" aria-hidden="true" />
      ) : (
        Icono && <Icono size={tamanoIcono} aria-hidden="true" />
      )}
      {children}
    </>
  );
  if (props.href) {
    return (
      <a className={clases} {...props}>
        {contenido}
      </a>
    );
  }
  return (
    <button
      type={type}
      className={clases}
      disabled={disabled}
      aria-busy={cargando || undefined}
      aria-disabled={cargando || undefined}
      {...props}
      onClick={(e) => {
        if (cargando) {
          e.preventDefault();
          return;
        }
        props.onClick?.(e);
      }}
    >
      {contenido}
    </button>
  );
}

export default Button;
