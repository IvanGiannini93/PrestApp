const VARIANTES = {
  primary: 'bg-marca hover:bg-marca-fuerte text-white',
  secondary: 'bg-fondo-suave hover:bg-borde text-texto',
  danger: 'bg-peligro hover:bg-peligro-fuerte text-white',
};

/**
 * Componente de botón reutilizable con variantes.
 * @param {Object} props
 * @param {'primary'|'secondary'|'danger'} props.variant - Variante visual
 * @param {boolean} props.disabled - Estado deshabilitado
 * @param {string} props.className - Clases adicionales
 * @param {React.ReactNode} props.children - Contenido del botón
 */
function Button({ variant = 'primary', disabled = false, className = '', children, ...props }) {
  return (
    <button
      className={`px-4 py-2 font-medium rounded-campo transition-colors disabled:opacity-50 disabled:cursor-not-allowed ${VARIANTES[variant]} ${className}`}
      disabled={disabled}
      {...props}
    >
      {children}
    </button>
  );
}

export default Button;
