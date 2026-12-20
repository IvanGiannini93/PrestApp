import api from './axiosConfig';

/**
 * Configuración del prestamista del admin: reglas de préstamo, zona horaria, nombre visible, firma de mails y color.
 * @returns {Promise} Respuesta con la configuración en `data.data`
 */
export const getConfiguracion = () => api.get('/configuracion');

/**
 * Guarda la configuración del prestamista. Rige desde el próximo préstamo.
 * @param {Object} data - Configuración completa (mismos campos que devuelve `getConfiguracion`)
 * @returns {Promise} Respuesta con la configuración guardada
 */
export const actualizarConfiguracion = (data) => api.put('/configuracion', data);

/**
 * Sube (o reemplaza) el logo del prestamista: PNG, JPG o WebP de hasta 200 KB.
 * @param {File} archivo - Imagen elegida
 * @returns {Promise} Respuesta con la marca nueva (`{ nombre, color, logo, ... }`) en `data.data`
 */
export const subirLogo = (archivo) => {
  const datos = new FormData();
  datos.append('archivo', archivo);
  // La instancia manda JSON por defecto, y con ese tipo axios convierte el FormData a JSON: se pide multipart (el
  // navegador agrega el boundary).
  return api.put('/configuracion/logo', datos, { headers: { 'Content-Type': 'multipart/form-data' } });
};

/**
 * Quita el logo del prestamista: vuelven las iniciales.
 * @returns {Promise} Respuesta con la marca sin logo en `data.data`
 */
export const borrarLogo = () => api.delete('/configuracion/logo');
