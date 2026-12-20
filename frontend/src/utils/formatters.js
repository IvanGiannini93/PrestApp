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
 * Fecha `yyyy-MM-dd` en palabras, sin año: «sábado 2 de enero». No usa `new Date('yyyy-MM-dd')`, que la corre un día.
 * @param {string} dateString - Fecha en formato ISO (yyyy-mm-dd)
 * @returns {string} Día de la semana, número y mes
 */
export function formatFechaLarga(dateString) {
  if (!dateString) return '-';
  const [y, m, d] = dateString.split('T')[0].split('-').map(Number);
  return new Date(y, m - 1, d)
    .toLocaleDateString('es-AR', { weekday: 'long', day: 'numeric', month: 'long' })
    .replace(',', '');
}

/**
 * Cuánto falta para una fecha, en palabras: «vence hoy», «falta 1 día», «faltan 14 días», «hace 10 días».
 * @param {string} dateString - Fecha en formato ISO (yyyy-mm-dd)
 * @returns {string} Distancia a hoy
 */
export function cuantoFalta(dateString) {
  const dias = diasHasta(dateString);
  if (dias === 0) return 'vence hoy';
  if (dias < 0) return `venció hace ${cantidad(-dias, 'día')}`;
  return dias === 1 ? 'falta 1 día' : `faltan ${cantidad(dias, 'día')}`;
}

/**
 * Enlace para escribirle por WhatsApp a un teléfono argentino, con un mensaje ya escrito.
 * @param {string} telefono - Como lo cargó el prestamista (con o sin 54, espacios o guiones)
 * @param {string} texto - Mensaje inicial
 * @param {boolean} [sinNumero=false] - Sin teléfono, igual arma el enlace: WhatsApp pide elegir el contacto
 * @returns {string|null} URL de wa.me, o `null` si no hay teléfono (y no se pidió `sinNumero`)
 */
export function enlaceWhatsApp(telefono, texto, sinNumero = false) {
  let numero = (telefono || '').replace(/\D/g, '');
  if (!numero) return sinNumero ? `https://wa.me/?text=${encodeURIComponent(texto)}` : null;
  // Sin código de país se asume Argentina (54) con el 9 de celulares.
  if (!numero.startsWith('54')) numero = `549${numero.replace(/^0/, '')}`;
  return `https://wa.me/${numero}?text=${encodeURIComponent(texto)}`;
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

/**
 * Cantidad con la palabra en singular o plural: «1 cuota», «3 cuotas», «1 día».
 * @param {number} n - Cantidad
 * @param {string} singular - Palabra para 1
 * @param {string} [plural] - Palabra para el resto (por defecto, el singular con «s»)
 * @returns {string} Cantidad y palabra
 */
export function cantidad(n, singular, plural = `${singular}s`) {
  return `${n} ${n === 1 ? singular : plural}`;
}

/**
 * Nombre del cliente de un préstamo, igual en todas las pantallas: nombre y apellido (el comercio va aparte).
 * @param {Object} prestamo - Préstamo con `clienteNombre` y `clienteApellido`
 * @returns {string} Nombre completo
 */
export function nombreDelCliente(prestamo) {
  return `${prestamo?.clienteNombre ?? ''} ${prestamo?.clienteApellido ?? ''}`.trim();
}

/** Palabras que no cuentan para las iniciales de un nombre. */
const SIN_INICIAL = new Set(['de', 'del', 'la', 'las', 'los', 'el', 'y', 'e', 'srl', 'sa', 's.a.', 's.r.l.']);

/**
 * Iniciales de un nombre, hasta dos: «Préstamos Demo» → «PD», «Créditos del Sur» → «CS», «Nuevo» → «NU».
 * @param {string} nombre - Nombre del prestamista
 * @returns {string} Iniciales en mayúscula
 */
export function iniciales(nombre) {
  const palabras = (nombre || '').trim().split(/\s+/).filter(Boolean);
  const importantes = palabras.filter((p) => !SIN_INICIAL.has(p.toLowerCase()));
  const usadas = importantes.length > 0 ? importantes : palabras;
  if (usadas.length === 0) return '';
  if (usadas.length === 1) return usadas[0].slice(0, 2).toUpperCase();
  return (usadas[0][0] + usadas[1][0]).toUpperCase();
}
