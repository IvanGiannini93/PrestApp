import { coloresDeMarca } from '../../theme/tokens';

/** Colores de la paleta (`ColorMarca` del backend) con su nombre. */
const NOMBRES = { VERDE: 'Verde', PETROLEO: 'Petróleo', AZUL: 'Azul', VIOLETA: 'Violeta', GRAFITO: 'Grafito' };

/**
 * Elección del color de marca entre los cinco de la paleta (todos AA). Son radios nativos (flechas para moverse,
 * lector de pantalla) con una muestra del color; el elegido lleva borde y check.
 * @param {Object} props
 * @param {string} props.valor - Color elegido (VERDE, PETROLEO...)
 * @param {Function} props.onChange - Recibe el evento del radio
 */
function SelectorDeColor({ valor, onChange }) {
  return (
    <fieldset>
      <legend className="text-apoyo font-medium text-texto">Color</legend>
      <p className="mb-2 text-apoyo text-texto-secundario">
        Se usa en botones, enlaces y en tu marca, en el panel, el portal de tus clientes y el login.
      </p>
      <div className="flex flex-wrap gap-2">
        {Object.entries(NOMBRES).map(([clave, nombre]) => (
          <label
            key={clave}
            className="flex min-h-11 cursor-pointer items-center gap-2 rounded-campo border border-borde-campo px-3 text-apoyo text-texto has-[:checked]:border-texto has-[:checked]:font-semibold has-[:focus-visible]:outline has-[:focus-visible]:outline-2 has-[:focus-visible]:outline-offset-2 has-[:focus-visible]:outline-foco"
          >
            <input
              type="radio"
              name="colorMarca"
              value={clave}
              checked={valor === clave}
              onChange={onChange}
              className="sr-only"
            />
            <span
              className="h-6 w-6 rounded-full"
              style={{ backgroundColor: coloresDeMarca[clave.toLowerCase()].marca }}
              aria-hidden="true"
            />
            {nombre}
            {valor === clave && <span aria-hidden="true">✓</span>}
          </label>
        ))}
      </div>
    </fieldset>
  );
}

export default SelectorDeColor;
