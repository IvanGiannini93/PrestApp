/**
 * Utilidades de validación para formularios.
 */

/**
 * Valida que un campo no esté vacío.
 * @param {string} value - Valor a validar
 * @param {string} fieldName - Nombre del campo para el mensaje de error
 * @returns {string|null} Mensaje de error o null si es válido
 */
export function validateRequired(value, fieldName) {
  if (!value || value.trim() === '') {
    return `${fieldName} es obligatorio`;
  }
  return null;
}

/**
 * Valida que un email tenga formato correcto.
 * @param {string} email - Email a validar
 * @returns {string|null} Mensaje de error o null si es válido
 */
export function validateEmail(email) {
  const regex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
  if (!email || !regex.test(email)) {
    return 'Email inválido';
  }
  return null;
}

/**
 * Valida un número de teléfono.
 * @param {string} phone - Teléfono a validar
 * @returns {string|null} Mensaje de error o null si es válido
 */
export function validatePhone(phone) {
  const regex = /^[+]?[\d\s()-]{7,20}$/;
  if (!phone || !regex.test(phone)) {
    return 'Teléfono inválido';
  }
  return null;
}

/** Largo mínimo de una contraseña (el mismo que valida el backend). */
export const LARGO_MINIMO_CONTRASENA = 6;

/** Requisito de la contraseña nueva, a la vista debajo del campo. */
export const AYUDA_CONTRASENA = `Al menos ${LARGO_MINIMO_CONTRASENA} caracteres`;

/**
 * Valida una contraseña nueva y su repetición.
 * @param {string} contrasena - Contraseña elegida
 * @param {string} repeticion - La misma, escrita de nuevo
 * @returns {string|null} Mensaje de error o null si es válida
 */
export function validarContrasenaNueva(contrasena, repeticion) {
  if (contrasena.length < LARGO_MINIMO_CONTRASENA) {
    return `La contraseña debe tener al menos ${LARGO_MINIMO_CONTRASENA} caracteres`;
  }
  if (contrasena !== repeticion) {
    return 'Las contraseñas no coinciden';
  }
  return null;
}
