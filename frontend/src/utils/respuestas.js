/**
 * Lectura de las respuestas del backend (`ApiResponse`): mensajes de error y páginas de Spring.
 */

/**
 * Mensaje de error de una respuesta del backend: los de validación (`errors`) o el `message`.
 * @param {Object} err - Error de axios
 * @param {string} porDefecto - Mensaje si el backend no manda ninguno (sin conexión, error inesperado)
 * @returns {string} Mensaje para mostrar
 */
export function mensajeDeError(err, porDefecto) {
  const data = err?.response?.data;
  if (data?.errors?.length > 0) {
    return data.errors.join('. ');
  }
  return data?.message || porDefecto;
}

/**
 * Filas y total de páginas de un `Page` de Spring (`response.data.data`). Acepta también una lista simple.
 * @param {Object|Array|null} data - Payload de la respuesta
 * @returns {{ filas: Array, totalPages: number }} Contenido de la página
 */
export function contenidoDePagina(data) {
  if (Array.isArray(data)) {
    return { filas: data, totalPages: 1 };
  }
  return { filas: data?.content || [], totalPages: data?.totalPages || 0 };
}
