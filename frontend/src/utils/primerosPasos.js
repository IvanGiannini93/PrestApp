import { guardar, leer } from './almacenamiento';

/**
 * «Revisá tus montos y tasas» se marca solo al abrir Configuración. El backend no guarda ese dato: se recuerda en este
 * navegador, por prestamista.
 */
const clave = (prestamista) => `prestapp.configuracionRevisada.${prestamista || ''}`;

/**
 * Marca que el admin ya vio su configuración.
 * @param {string} prestamista - Nombre del prestamista de la sesión
 */
export const marcarConfiguracionRevisada = (prestamista) => guardar(clave(prestamista), true);

/**
 * Si el admin ya vio su configuración en este navegador.
 * @param {string} prestamista - Nombre del prestamista de la sesión
 * @returns {boolean} Si la revisó
 */
export const configuracionRevisada = (prestamista) => Boolean(leer(clave(prestamista)));
