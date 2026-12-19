import { useState } from 'react';
import { UserPlus } from 'lucide-react';
import Input from '../common/Input';
import Button from '../common/Button';
import { coincide } from '../../utils/busqueda';

/** Cuántos clientes se listan mientras se busca. */
const MAXIMO = 6;

/**
 * Elegir un cliente buscando por nombre, comercio o documento (sin tildes), o crear uno nuevo sin salir del formulario.
 * @param {Object} props
 * @param {Array} props.clientes - Todos los clientes, en orden alfabético
 * @param {string} props.valor - ID del cliente elegido (texto; vacío si no hay)
 * @param {Function} props.onElegir - Recibe el ID elegido (texto; vacío para cambiar)
 * @param {Function} props.onCrear - Abre el alta de un cliente nuevo
 * @param {string} [props.error] - Error del campo
 */
function SelectorCliente({ clientes, valor, onElegir, onCrear, error }) {
  const [texto, setTexto] = useState('');
  const elegido = clientes.find((c) => String(c.id) === String(valor));
  const nombre = (c) => c.nombreCompleto || c.razonSocial;

  if (elegido) {
    return (
      <div>
        <p className="block text-apoyo font-medium text-texto mb-1">Cliente</p>
        <div className="flex items-center justify-between gap-3 rounded-campo border border-borde-campo px-3 min-h-11">
          <span className="min-w-0 truncate text-cuerpo text-texto">
            {nombre(elegido)}
            {elegido.razonSocial && elegido.nombreCompleto && (
              <span className="text-apoyo text-texto-secundario"> · {elegido.razonSocial}</span>
            )}
          </span>
          <Button variant="texto" size="sm" onClick={() => onElegir('')}>
            Cambiar
          </Button>
        </div>
      </div>
    );
  }

  const coincidentes = clientes
    .filter((c) => coincide(texto, [c.nombreCompleto, c.razonSocial, c.documento]))
    .slice(0, MAXIMO);

  return (
    <fieldset className="space-y-2">
      <legend className="block text-apoyo font-medium text-texto mb-1">Cliente</legend>
      <Input
        type="busqueda"
        value={texto}
        onChange={(e) => setTexto(e.target.value)}
        placeholder="Buscar por nombre, comercio o documento"
        aria-label="Buscar cliente"
        error={error}
      />
      <ul className="rounded-campo border border-borde divide-y divide-borde">
        {coincidentes.map((c) => (
          <li key={c.id}>
            <button
              type="button"
              onClick={() => onElegir(String(c.id))}
              className="flex w-full min-h-11 flex-col justify-center px-3 py-2 text-left hover:bg-fondo-suave focus-visible:outline focus-visible:outline-2 focus-visible:outline-foco"
            >
              <span className="text-cuerpo text-texto">{nombre(c)}</span>
              <span className="text-minimo text-texto-secundario">
                {[c.razonSocial && c.nombreCompleto ? c.razonSocial : null, c.documento].filter(Boolean).join(' · ')}
              </span>
            </button>
          </li>
        ))}
        {coincidentes.length === 0 && (
          <li className="px-3 py-2 text-apoyo text-texto-secundario">Ningún cliente coincide.</li>
        )}
        <li>
          <button
            type="button"
            onClick={onCrear}
            className="flex w-full min-h-11 items-center gap-2 px-3 text-left text-cuerpo font-medium text-marca hover:bg-marca-suave focus-visible:outline focus-visible:outline-2 focus-visible:outline-foco"
          >
            <UserPlus size={20} aria-hidden="true" />
            Crear cliente nuevo
          </button>
        </li>
      </ul>
    </fieldset>
  );
}

export default SelectorCliente;
