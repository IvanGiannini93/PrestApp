/** Slug del panel de la plataforma (SUPERADMIN): no es un prestamista. */
export const SLUG_PLATAFORMA = 'admin';

const CLAVE = 'prestamista';

/**
 * Prestamista de esta pestaña:
 * 1. `?prestamista=<slug>` en la URL (desarrollo, sin subdominio): se recuerda en `sessionStorage` para que
 *    sobreviva a las redirecciones a `/login`.
 * 2. El que se recordó antes en esta pestaña.
 * 3. El subdominio (`<slug>.<dominio>`), si el host tiene al menos tres partes.
 * Sin ninguno (localhost sin parámetro), `null`: el backend usa su prestamista por defecto.
 * @returns {string|null} Slug del prestamista
 */
export function slugDelPrestamista() {
  const delParametro = new URLSearchParams(window.location.search).get(CLAVE);
  if (delParametro) {
    const slug = delParametro.trim().toLowerCase();
    sessionStorage.setItem(CLAVE, slug);
    return slug;
  }
  const recordado = sessionStorage.getItem(CLAVE);
  if (recordado) {
    return recordado;
  }
  const partes = window.location.hostname.split('.');
  return partes.length >= 3 ? partes[0].toLowerCase() : null;
}

/**
 * Slug para mandar en el body (login y recuperación). Con subdominio no hace falta: el backend lo toma del Host.
 * @returns {string|undefined} Slug explícito, solo si vino por parámetro o quedó recordado
 */
export function slugExplicito() {
  const delParametro = new URLSearchParams(window.location.search).get(CLAVE);
  return delParametro?.trim().toLowerCase() || sessionStorage.getItem(CLAVE) || undefined;
}
