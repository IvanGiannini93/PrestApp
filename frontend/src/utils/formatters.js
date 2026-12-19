/**
 * Utilidades de formateo para la aplicación.
 */

/**
 * Formatea un número como moneda (ARS).
 * @param {number} amount - Monto a formatear
 * @returns {string} Monto formateado como moneda
 */
export function formatCurrency(amount) {
  return new Intl.NumberFormat('es-AR', {
    style: 'currency',
    currency: 'ARS',
    minimumFractionDigits: 2,
  }).format(amount);
}

/**
 * Formatea una fecha ISO a formato legible.
 * @param {string} dateString - Fecha en formato ISO (yyyy-mm-dd)
 * @returns {string} Fecha formateada (dd/mm/yyyy)
 */
export function formatDate(dateString) {
  if (!dateString) return '-';
  // Parsear manualmente para evitar problemas de timezone
  const parts = dateString.split('T')[0].split('-');
  if (parts.length === 3) {
    return `${parts[2]}/${parts[1]}/${parts[0]}`;
  }
  const date = new Date(dateString);
  return new Intl.DateTimeFormat('es-AR', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    timeZone: 'UTC',
  }).format(date);
}

/**
 * Formatea un porcentaje.
 * @param {number} value - Valor del porcentaje
 * @returns {string} Porcentaje formateado
 */
export function formatPercent(value) {
  return `${value}%`;
}

/**
 * Días que faltan desde hoy (fecha local) hasta una fecha `yyyy-MM-dd`; negativo si ya pasó.
 * No usa `new Date('yyyy-MM-dd')`, que la interpreta en UTC y corre el día.
 * @param {string} dateString - Fecha en formato ISO (yyyy-mm-dd)
 * @returns {number} Días hasta la fecha (0 = hoy)
 */
export function diasHasta(dateString) {
  const [y, m, d] = dateString.split('T')[0].split('-').map(Number);
  const objetivo = new Date(y, m - 1, d);
  const hoy = new Date();
  hoy.setHours(0, 0, 0, 0);
  return Math.round((objetivo - hoy) / (1000 * 60 * 60 * 24));
}

/**
 * Fecha local `yyyy-MM-dd` a tantos días de hoy (negativo: en el pasado).
 * @param {number} dias - Días desde hoy (0 = hoy)
 * @returns {string} Fecha en formato ISO
 */
export function fechaEnDias(dias = 0) {
  const fecha = new Date();
  fecha.setDate(fecha.getDate() + dias);
  const dosCifras = (n) => String(n).padStart(2, '0');
  return `${fecha.getFullYear()}-${dosCifras(fecha.getMonth() + 1)}-${dosCifras(fecha.getDate())}`;
}

/**
 * Monto sin formato (`10000.5`, como lo guarda un formulario) → texto para editar con separador de miles (`10.000,5`).
 * Respeta lo que se está escribiendo: una coma final o ceros decimales se conservan.
 * @param {string|number} valor - Monto con punto decimal, o vacío
 * @returns {string} Monto con puntos de miles y coma decimal
 */
export function montoEditable(valor) {
  if (valor === null || valor === undefined || valor === '') return '';
  const [entero, decimales] = String(valor).split('.');
  const miles = entero.replace(/\B(?=(\d{3})+(?!\d))/g, '.');
  return decimales === undefined ? miles : `${miles},${decimales}`;
}

/**
 * Texto escrito en un campo de monto (`10.000,5`) → monto sin formato (`10000.5`): solo dígitos y una coma
 * decimal con hasta dos decimales.
 * @param {string} texto - Lo que escribió la persona
 * @returns {string} Monto con punto decimal, o vacío
 */
export function montoSinFormato(texto) {
  const [entero, ...resto] = texto.replace(/[^\d,]/g, '').split(',');
  const sinCeros = entero.replace(/^0+(?=\d)/, '');
  return resto.length ? `${sinCeros || '0'}.${resto.join('').slice(0, 2)}` : sinCeros;
}
