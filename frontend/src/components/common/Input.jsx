/**
 * Componente de input reutilizable con label y error.
 * @param {Object} props
 * @param {string} props.label - Etiqueta del campo
 * @param {string} props.error - Mensaje de error
 * @param {string} props.type - Tipo de input
 */
function Input({ label, error, type = 'text', id, className = '', ...props }) {
  return (
    <div className={className}>
      {label && (
        <label htmlFor={id} className="block text-apoyo font-medium text-texto mb-1">
          {label}
        </label>
      )}
      <input
        id={id}
        type={type}
        className={`w-full px-3 py-2 bg-superficie border rounded-campo focus:outline-none focus:ring-2 focus:ring-foco focus:border-transparent ${
          error ? 'border-peligro' : 'border-borde-campo'
        }`}
        {...props}
      />
      {error && <p className="mt-1 text-apoyo text-peligro">{error}</p>}
    </div>
  );
}

export default Input;
