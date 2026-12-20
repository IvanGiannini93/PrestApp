/**
 * Texto para comparar en una búsqueda: minúsculas, sin tildes y con un solo espacio entre palabras («María  José» →
 * «maria jose»). Es el mismo criterio que la búsqueda de préstamos del backend.
 * @param {string} texto - Texto original
 * @returns {string} Texto normalizado
 */
export const normalizar = (texto) =>
  (texto || '').normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase().trim().replace(/\s+/g, ' ');

/**
 * Si lo buscado parece un documento («30.111.222», «20-30111222-5»), sus dígitos; si no, vacío.
 * @param {string} buscado - Lo que escribió el usuario
 * @returns {string} Dígitos o vacío
 */
const digitosDeDocumento = (buscado) => (/^\d[\d.\s-]*$/.test(buscado.trim()) ? buscado.replace(/\D/g, '') : '');

/**
 * Si un texto buscado aparece en alguno de los campos, sin importar mayúsculas ni tildes. Un documento se encuentra
 * con o sin puntos.
 * @param {string} buscado - Lo que escribió el usuario (vacío: todo coincide)
 * @param {Array<string>} campos - Valores donde buscar
 * @returns {boolean} Si coincide
 */
export const coincide = (buscado, campos) => {
  const b = normalizar(buscado);
  const digitos = digitosDeDocumento(b);
  return (
    !b ||
    campos.some(
      (campo) =>
        normalizar(campo).includes(b) ||
        (digitos &&
          String(campo || '')
            .replace(/\D/g, '')
            .includes(digitos))
    )
  );
};
