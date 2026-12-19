import { useId, useState } from 'react';
import { Eye, EyeOff, Search } from 'lucide-react';
import { montoEditable, montoSinFormato } from '../../utils/formatters';

const BASE =
  'w-full min-h-11 px-3 py-2 text-cuerpo text-texto bg-superficie border rounded-campo placeholder:text-texto-secundario focus:outline-none focus:ring-2 focus:ring-foco focus:border-transparent disabled:bg-fondo-suave disabled:cursor-not-allowed read-only:bg-fondo-suave';

/**
 * Campo de formulario con etiqueta, ayuda y error enlazados (`aria-describedby`).
 * - `type="monto"`: muestra separador de miles (10.000,50) y entrega el número sin formato (`10000.50`) en
 *   `e.target.value`.
 * - `type="porcentaje"`: número con el signo % a la derecha.
 * - `type="password"`: botón «Mostrar» para ver lo escrito.
 * - `type="busqueda"`: campo de búsqueda con lupa a la izquierda.
 * - `as="select"` (con `<option>` como hijos) o `as="textarea"`.
 * @param {Object} props
 * @param {string} props.label - Etiqueta del campo
 * @param {string} props.ayuda - Texto de ayuda debajo (requisitos, formato)
 * @param {string} props.error - Mensaje de error
 * @param {'input'|'select'|'textarea'} props.as - Elemento
 * @param {string} props.type - Tipo de input, más `monto` y `porcentaje`
 * @param {string} props.id - Id del campo (si falta, se genera uno)
 * @param {string} props.className - Clases del contenedor
 */
function Input({ label, ayuda, error, as = 'input', type = 'text', id, className = '', children, ...props }) {
  const idGenerado = useId();
  const campoId = id || idGenerado;
  const [visible, setVisible] = useState(false);

  const idAyuda = ayuda ? `${campoId}-ayuda` : null;
  const idError = error ? `${campoId}-error` : null;
  const descripcion = [idAyuda, idError].filter(Boolean).join(' ') || undefined;
  const borde = error ? 'border-peligro' : 'border-borde-campo';

  const comunes = {
    id: campoId,
    'aria-invalid': error ? true : undefined,
    'aria-describedby': descripcion,
    ...props,
  };

  let campo;
  if (as === 'select') {
    campo = (
      <select {...comunes} className={`${BASE} ${borde}`}>
        {children}
      </select>
    );
  } else if (as === 'textarea') {
    campo = <textarea {...comunes} className={`${BASE} ${borde}`} />;
  } else if (type === 'monto') {
    const { value, onChange, ...resto } = comunes;
    campo = (
      <div className="relative">
        <span className="absolute left-3 top-1/2 -translate-y-1/2 text-texto-secundario" aria-hidden="true">
          $
        </span>
        <input
          {...resto}
          type="text"
          inputMode="decimal"
          value={montoEditable(value)}
          onChange={(e) => onChange?.({ target: { value: montoSinFormato(e.target.value) } })}
          className={`${BASE} ${borde} pl-7`}
        />
      </div>
    );
  } else if (type === 'porcentaje') {
    campo = (
      <div className="relative">
        <input {...comunes} type="number" inputMode="decimal" className={`${BASE} ${borde} pr-8`} />
        <span className="absolute right-3 top-1/2 -translate-y-1/2 text-texto-secundario" aria-hidden="true">
          %
        </span>
      </div>
    );
  } else if (type === 'busqueda') {
    campo = (
      <div className="relative">
        <Search
          size={20}
          className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-texto-secundario"
          aria-hidden="true"
        />
        <input {...comunes} type="search" className={`${BASE} ${borde} pl-10`} />
      </div>
    );
  } else if (type === 'password') {
    campo = (
      <div className="relative">
        <input {...comunes} type={visible ? 'text' : 'password'} className={`${BASE} ${borde} pr-12`} />
        <button
          type="button"
          onClick={() => setVisible(!visible)}
          aria-label={visible ? 'Ocultar contraseña' : 'Mostrar contraseña'}
          aria-pressed={visible}
          aria-controls={campoId}
          className="absolute right-0 top-0 h-full w-11 flex items-center justify-center text-texto-secundario hover:text-texto rounded-r-campo"
        >
          {visible ? <EyeOff size={20} aria-hidden="true" /> : <Eye size={20} aria-hidden="true" />}
        </button>
      </div>
    );
  } else {
    campo = <input {...comunes} type={type} className={`${BASE} ${borde}`} />;
  }

  return (
    <div className={className}>
      {label && (
        <label htmlFor={campoId} className="block text-apoyo font-medium text-texto mb-1">
          {label}
        </label>
      )}
      {campo}
      {ayuda && (
        <p id={idAyuda} className="mt-1 text-apoyo text-texto-secundario">
          {ayuda}
        </p>
      )}
      {error && (
        <p id={idError} className="mt-1 text-apoyo text-peligro">
          {error}
        </p>
      )}
    </div>
  );
}

export default Input;
