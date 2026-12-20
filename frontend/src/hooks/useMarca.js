import { useContext } from 'react';
import { MarcaContext } from '../context/marcaContextValue';

/**
 * Marca del prestamista de la sesión. `marca` es `{ nombre, color, logo }` (mientras carga, solo el nombre de la
 * sesión) o `null` sin prestamista (superadmin); `actualizarMarca(marca)` la reemplaza y repinta la app (Configuración, al cambiar color o logo).
 * @returns {{ marca: Object|null, actualizarMarca: Function }}
 * @throws {Error} Si se usa fuera del MarcaProvider
 */
export function useMarca() {
  const context = useContext(MarcaContext);
  if (!context) {
    throw new Error('useMarca debe usarse dentro de un MarcaProvider');
  }
  return context;
}
