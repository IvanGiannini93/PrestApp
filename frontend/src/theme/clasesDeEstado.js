/**
 * Clases de Tailwind de cada color de estado (fondo suave + texto), para badges, alertas y avisos.
 * Las cadenas van completas para que Tailwind las encuentre al compilar.
 * @type {Record<'exito'|'neutro'|'aviso'|'error'|'info', string>}
 */
export const CLASES_DE_ESTADO = {
  exito: 'bg-exito-fondo text-exito',
  neutro: 'bg-neutro-fondo text-neutro',
  aviso: 'bg-aviso-fondo text-aviso',
  error: 'bg-error-fondo text-error',
  info: 'bg-info-fondo text-info',
};
