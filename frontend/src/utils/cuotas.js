/** Días entre cuotas de cada frecuencia (MENSUAL va por mes calendario). Igual que `FrecuenciaPago` del backend. */
const DIAS = { DIARIA: 1, SEMANAL: 7, QUINCENAL: 14 };

/** Cómo se nombra cada frecuencia en plural («4 cuotas semanales»). */
export const FRECUENCIAS = [
  { value: 'DIARIA', label: 'Diaria', plural: 'diarias' },
  { value: 'SEMANAL', label: 'Semanal', plural: 'semanales' },
  { value: 'QUINCENAL', label: 'Quincenal (cada 14 días)', plural: 'quincenales' },
  { value: 'MENSUAL', label: 'Mensual', plural: 'mensuales' },
];

/** `yyyy-MM-dd` de una fecha local, sin pasar por UTC. */
const iso = (fecha) =>
  `${fecha.getFullYear()}-${String(fecha.getMonth() + 1).padStart(2, '0')}-${String(fecha.getDate()).padStart(2, '0')}`;

/**
 * Fecha de vencimiento de la cuota `numero`, como la calcula el backend: la 1 cae en el primer cobro; mensual suma meses
 * calendario desde ahí (31/01 → 28/02 → 31/03); las demás, días fijos. Después se suman los días de gracia.
 * @param {string} primerCobro - `yyyy-MM-dd`
 * @param {string} frecuencia - DIARIA, SEMANAL, QUINCENAL o MENSUAL
 * @param {number} numero - Número de cuota, desde 1
 * @param {number} diasGracia - Días de gracia
 * @returns {string} Vencimiento `yyyy-MM-dd`
 */
export function fechaCuota(primerCobro, frecuencia, numero, diasGracia = 0) {
  const [y, m, d] = primerCobro.split('-').map(Number);
  let fecha;
  if (frecuencia === 'MENSUAL') {
    const ultimoDelMes = new Date(y, m - 1 + numero, 0).getDate();
    fecha = new Date(y, m - 2 + numero, Math.min(d, ultimoDelMes));
  } else {
    fecha = new Date(y, m - 1, d + DIAS[frecuencia] * (numero - 1));
  }
  fecha.setDate(fecha.getDate() + diasGracia);
  return iso(fecha);
}

/**
 * Lo que va a pasar con un préstamo antes de crearlo, con las reglas del backend: total = monto × (1 + interés/100)
 * redondeado a centavos; cada cuota, el total dividido redondeado hacia abajo; el residuo va a la última.
 * @param {Object} datos - `monto`, `tasaInteres`, `plazo`, `frecuencia`, `fechaInicio`, `diasGracia`
 * @returns {Object|null} `{ total, ganancia, cuota, ultima, cantidad, primera, ultimaFecha }`, o `null` si falta algo
 */
export function simularPrestamo({ monto, tasaInteres, plazo, frecuencia, fechaInicio, diasGracia }) {
  const capital = Number(monto);
  const tasa = Number(tasaInteres);
  const cantidad = parseInt(plazo, 10);
  if (!(capital > 0) || !(tasa >= 0) || tasaInteres === '' || !(cantidad > 0)) return null;
  const centavos = Math.round(capital * (1 + tasa / 100) * 100);
  const cuota = Math.floor(centavos / cantidad);
  const gracia = parseInt(diasGracia, 10) || 0;
  return {
    total: centavos / 100,
    ganancia: centavos / 100 - capital,
    cuota: cuota / 100,
    ultima: (centavos - cuota * (cantidad - 1)) / 100,
    cantidad,
    primera: fechaInicio ? fechaCuota(fechaInicio, frecuencia, 1, gracia) : null,
    ultimaFecha: fechaInicio ? fechaCuota(fechaInicio, frecuencia, cantidad, gracia) : null,
  };
}

/**
 * Cómo queda un préstamo en curso al cargarlo: cuántas de las cuotas sin cobrar ya vencieron (quedan atrasadas) y
 * cuánto se cobró antes, con las mismas reglas que el backend.
 * @param {Object} datos - Los de `simularPrestamo`, más `cuotasCobradas` y `pagoParcial`
 * @param {string} hoy - `yyyy-MM-dd`
 * @returns {Object|null} `{ cobrado, atrasadas }`, o `null` si falta algo
 */
export function simularEnCurso(datos, hoy) {
  const simulacion = simularPrestamo(datos);
  const cobradas = parseInt(datos.cuotasCobradas, 10);
  if (!simulacion || !datos.fechaInicio || !(cobradas >= 0) || cobradas >= simulacion.cantidad) return null;
  const gracia = parseInt(datos.diasGracia, 10) || 0;
  let atrasadas = 0;
  for (let numero = cobradas + 1; numero <= simulacion.cantidad; numero++) {
    if (fechaCuota(datos.fechaInicio, datos.frecuencia, numero, gracia) < hoy) atrasadas++;
  }
  const parcial = Number(datos.pagoParcial) || 0;
  return { cobrado: Math.round((simulacion.cuota * cobradas + parcial) * 100) / 100, atrasadas };
}
