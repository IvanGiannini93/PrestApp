import axios from 'axios';
import { borrarSesion, leerSesion } from '../utils/sesionGuardada';

/**
 * Instancia de Axios configurada para comunicarse con el backend.
 * Incluye interceptores para manejo de JWT y errores globales.
 */
const api = axios.create({
  baseURL: '/api/v1',
  headers: {
    'Content-Type': 'application/json',
  },
});

/**
 * Interceptor de request: agrega el token JWT si existe.
 */
api.interceptors.request.use(
  (config) => {
    const token = leerSesion()?.token;
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

/**
 * Interceptor de response: maneja errores de autenticación.
 */
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && !error.config.url.includes('/auth/login')) {
      // Termina la sesión en todas las pestañas: las demás se enteran y vuelven al login.
      borrarSesion();
      window.location.href = '/login';
    }
    return Promise.reject(error);
  }
);

export default api;
