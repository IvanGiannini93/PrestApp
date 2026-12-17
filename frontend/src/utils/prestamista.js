/** Slug del panel de la plataforma (SUPERADMIN): no es un prestamista. */
export const SLUG_PLATAFORMA = 'admin';

const CLAVE = 'prestamista';

/**
 * Subdominio del host (`<slug>.<dominio>`), si lo hay: al menos tres partes y no es una IP.
 * @returns {string|null} Slug del subdominio
 */
function slugDelSubdominio() {
  const { hostname } = window.location;
  const partes = hostname.split('.');
  if (partes.length < 3 || /^[\d.]+$/.test(hostname)) {
    return null;
  }
  return partes[0].toLowerCase();
}

/**
 * Slug que se eligió sin subdominio (desarrollo): `?prestamista=<slug>` en la URL, que se recuerda en
 * `sessionStorage` para que sobreviva a las redirecciones a `/login`, o el recordado antes en esta pestaña.
 * @returns {string|null} Slug elegido
 */
function slugElegido() {
  const delParametro = new URLSearchParams(window.location.search).get(CLAVE);
  if (delParametro) {
    const slug = delParametro.trim().toLowerCase();
    sessionStorage.setItem(CLAVE, slug);
    return slug;
  }
  return sessionStorage.getItem(CLAVE);
}

/**
 * Prestamista de esta pestaña. Con subdominio manda el subdominio (en producción no se puede elegir otro); sin
 * subdominio, el elegido por parámetro. Sin ninguno (localhost sin parámetro), `null`: el backend usa su prestamista
 * por defecto.
 * @returns {string|null} Slug del prestamista
 */
export function slugDelPrestamista() {
  return slugDelSubdominio() || slugElegido();
}

/**
 * Slug para mandar en el body (login y recuperación): solo sin subdominio. Con subdominio el backend lo toma del
 * `Host`, y mandar otro haría fallar el login.
 * @returns {string|undefined} Slug explícito
 */
export function slugExplicito() {
  return slugDelSubdominio() ? undefined : slugElegido() || undefined;
}
