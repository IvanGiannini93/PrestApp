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

/**
 * Reparte los mensajes de error del backend entre los campos de un formulario. El backend no dice el campo: se
 * asigna el mensaje al primer campo cuya palabra clave aparece en él («Ya existe un cliente con el documento…» →
 * `documento`). Lo que no corresponde a ningún campo queda en `general`.
 * @param {Object} err - Error de axios
 * @param {Object<string, string[]>} claves - Campo → palabras que lo identifican en el mensaje
 * @param {string} porDefecto - Mensaje general si el backend no manda ninguno
 * @returns {{ campos: Object<string, string>, general: string|null }} Errores por campo y error general
 */
export function erroresPorCampo(err, claves, porDefecto) {
  const data = err?.response?.data;
  const mensajes = data?.errors?.length > 0 ? data.errors : [data?.message || porDefecto];
  const campos = {};
  const sueltos = [];
  for (const mensaje of mensajes) {
    const texto = mensaje.toLowerCase();
    const campo = Object.keys(claves).find((c) => !campos[c] && claves[c].some((clave) => texto.includes(clave)));
    if (campo) campos[campo] = mensaje;
    else sueltos.push(mensaje);
  }
  return { campos, general: sueltos.length > 0 ? sueltos.join('. ') : null };
}
