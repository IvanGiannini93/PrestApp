/**
 * Acceso a `localStorage` que nunca falla: sin almacenamiento (modo privado estricto, cuota llena) o con un valor
 * ilegible, se comporta como si no hubiera nada guardado. Los valores se guardan como JSON.
 */

/**
 * Lee un valor guardado.
 * @param {string} clave - Clave
 * @returns {*} El valor, o `null` si no hay o no se puede leer
 */
export function leer(clave) {
  try {
    return JSON.parse(localStorage.getItem(clave) ?? 'null');
  } catch {
    return null;
  }
}

/**
 * Guarda un valor (si no se puede, no pasa nada).
 * @param {string} clave - Clave
 * @param {*} valor - Valor serializable a JSON
 */
export function guardar(clave, valor) {
  try {
    localStorage.setItem(clave, JSON.stringify(valor));
  } catch {
    // Sin almacenamiento: el dato se pierde, nada más.
  }
}

/**
 * Borra un valor.
 * @param {string} clave - Clave
 */
export function borrar(clave) {
  try {
    localStorage.removeItem(clave);
  } catch {
    // Nada que borrar.
  }
}
