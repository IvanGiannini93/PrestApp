/**
 * Tokens de diseño de PrestApp: la única fuente de colores, tipografía, radios y sombras.
 * Tailwind los lee (tailwind.config.js) y los publica como variables CSS; los componentes usan solo sus nombres
 * (`bg-marca`, `text-texto-secundario`, `text-monto`), nunca un color directo. Es un archivo de datos para que
 * sirva también a una futura app mobile. Ver docs/ux/diagnostico-v2.1.md, sección 3.
 */

/**
 * Colores de marca que puede elegir un prestamista (`ColorMarca` del backend, en minúscula), con sus variantes:
 * `fuerte` (23 % más oscuro) para hover y texto sobre `suave` (90 % hacia blanco). Todos AA: marca con texto blanco
 * (≥ 5,3:1), fuerte sobre suave (≥ 6,8:1) y marca sobre suave (≥ 4,6:1); ninguno se confunde con los de estado.
 */
export const coloresDeMarca = {
  verde: { marca: '#217A4B', fuerte: '#1B5E3B', suave: '#E8F4ED' },
  petroleo: { marca: '#0F766E', fuerte: '#0C5B55', suave: '#E7F1F1' },
  azul: { marca: '#1D4ED8', fuerte: '#163CA6', suave: '#E8EDFB' },
  violeta: { marca: '#6D28D9', fuerte: '#541FA7', suave: '#F0EAFB' },
  grafito: { marca: '#334155', fuerte: '#273241', suave: '#EBECEE' },
};

/** `#217A4B` → `33 122 75`: el formato de las variables CSS, para que Tailwind aplique opacidad (`bg-marca/50`). */
export const canales = (hex) => [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16)).join(' ');

/** Colores base. El contraste indicado es contra blanco (o con texto blanco, en los de fondo). */
export const colores = {
  marca: coloresDeMarca.verde.marca, // botón principal, ítem activo. Cambia por prestamista (utils/colorDeMarca.js).
  'marca-fuerte': coloresDeMarca.verde.fuerte, // hover y texto sobre marca-suave
  'marca-suave': coloresDeMarca.verde.suave, // fondo del ítem activo
  texto: '#111827', // títulos, montos y datos (17,74:1)
  'texto-secundario': '#4B5563', // etiquetas y ayudas (7,56:1)
  'borde-campo': '#7F8998', // borde de campos: 3,54:1 con blanco y >= 3,2:1 sobre fondo y fondo-suave (WCAG 1.4.11)
  borde: '#E5E7EB', // separadores y bordes de tarjeta (decorativo)
  fondo: '#F7F9F8', // fondo de página
  'fondo-suave': '#F3F4F6', // fondos secundarios: cabecera de tabla, hover, pestañas
  superficie: '#FFFFFF', // tarjetas, modales, campos
  'sobre-marca': '#FFFFFF', // texto e íconos sobre marca o peligro
  foco: '#1D4ED8', // contorno de foco, igual para todas las marcas (6,70:1)
  peligro: '#B91C1C', // acción irreversible (6,47:1 con blanco)
  'peligro-fuerte': '#991B1B', // hover de peligro
};

/** Colores de estado: significan siempre lo mismo, en todas las marcas. Texto sobre su fondo, todos AA. */
export const estados = {
  exito: { texto: '#166534', fondo: '#DCFCE7' }, // Pagada, Completado (6,49:1)
  neutro: { texto: '#374151', fondo: '#F3F4F6' }, // Pendiente, Cancelado, Anulado, Suspendido (9,37:1)
  aviso: { texto: '#92400E', fondo: '#FEF3C7' }, // Vence hoy (6,37:1)
  error: { texto: '#991B1B', fondo: '#FEE2E2' }, // Atrasada (6,80:1)
  info: { texto: '#1E40AF', fondo: '#DBEAFE' }, // Activo (7,15:1)
};

/**
 * Series de los gráficos de Reportes. Fijos (no siguen la marca, que cambia por prestamista) y validados con el
 * validador de paletas de dataviz: contraste >= 3:1 con la superficie y separación para daltonismo.
 */
export const series = {
  ganancia: '#217A4B', // intereses cobrados; también lo cobrado en la cartera
  capital: '#3B6FD4', // capital devuelto; también lo que falta cobrar
  vencido: '#991B1B', // cuotas atrasadas
};

/** Escala tipográfica: [tamaño, { lineHeight, fontWeight }]. */
export const tipografia = {
  monto: ['2rem', { lineHeight: '2.5rem', fontWeight: '700' }], // 32/40: próxima cuota, total a cobrar
  titulo: ['1.5rem', { lineHeight: '2rem', fontWeight: '700' }], // 24/32: un h1 por pantalla
  seccion: ['1.125rem', { lineHeight: '1.75rem', fontWeight: '600' }], // 18/28: tarjetas y modales
  cuerpo: ['1rem', { lineHeight: '1.5rem' }], // 16/24: texto y campos (menos hace zoom en iOS)
  apoyo: ['0.875rem', { lineHeight: '1.25rem' }], // 14/20: etiquetas, tablas, badges
  minimo: ['0.75rem', { lineHeight: '1rem', fontWeight: '500' }], // 12/16: solo datos accesorios
};

/** Familia: Inter (servida desde la app) con la del sistema de respaldo. */
export const fuente = ['"Inter Variable"', 'system-ui', '-apple-system', '"Segoe UI"', 'Roboto', 'sans-serif'];

/** Radios: campos y botones, tarjetas y modales (los badges usan `rounded-full`). */
export const radios = { campo: '0.5rem', tarjeta: '0.75rem' };

/** Sombras: tarjetas sin sombra (con borde); baja para menús; alta para modales y avisos. */
export const sombras = {
  baja: '0 1px 3px 0 rgb(17 24 39 / 0.08), 0 1px 2px -1px rgb(17 24 39 / 0.08)',
  alta: '0 10px 25px -5px rgb(17 24 39 / 0.15), 0 8px 10px -6px rgb(17 24 39 / 0.1)',
};
