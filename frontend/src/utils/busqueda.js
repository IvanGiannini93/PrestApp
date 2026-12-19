/**
 * Texto para comparar en una búsqueda: minúsculas y sin tildes («María» → «maria»).
 * @param {string} texto - Texto original
 * @returns {string} Texto normalizado
 */
export const normalizar = (texto) => (texto || '').normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase().trim();

/**
 * Si un texto buscado aparece en alguno de los campos, sin importar mayúsculas ni tildes.
 * @param {string} buscado - Lo que escribió el usuario (vacío: todo coincide)
 * @param {Array<string>} campos - Valores donde buscar
 * @returns {boolean} Si coincide
 */
export const coincide = (buscado, campos) => {
  const b = normalizar(buscado);
  return !b || campos.some((campo) => normalizar(campo).includes(b));
};
