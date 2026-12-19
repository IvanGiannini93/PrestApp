import {
  Banknote,
  Building2,
  ChartColumn,
  House,
  Lock,
  HandCoins,
  ReceiptText,
  Settings,
  User,
  Users,
} from 'lucide-react';

/**
 * Navegación de cada rol: la única lista que alimenta la barra lateral (desde 1024 px) y la inferior (debajo).
 * - `principal`: secciones; las que tienen `barra` van en la barra inferior y el resto, en «Más».
 * - `nuevo`: acción destacada en el centro de la barra inferior (opcional).
 * - `cuenta`: prefijo de las rutas de perfil y contraseña.
 */
export const NAVEGACION = {
  ADMIN: {
    subtitulo: 'Panel Administrador',
    cuenta: '/admin',
    principal: [
      { to: '/admin/dashboard', label: 'Inicio', icono: House, barra: true },
      { to: '/admin/clientes', label: 'Clientes', icono: Users, barra: true },
      { to: '/admin/prestamos', label: 'Préstamos', icono: Banknote, barra: true },
      { to: '/admin/reportes', label: 'Reportes', icono: ChartColumn },
      { to: '/admin/configuracion', label: 'Configuración', icono: Settings },
    ],
    nuevo: { to: '/admin/prestamos?nuevo=true', label: 'Nuevo préstamo', icono: HandCoins },
  },
  SUPERADMIN: {
    subtitulo: 'Panel Plataforma',
    cuenta: '/plataforma',
    principal: [{ to: '/plataforma/prestamistas', label: 'Prestamistas', icono: Building2, barra: true }],
  },
  CLIENTE: {
    subtitulo: 'Portal Cliente',
    cuenta: '/cliente',
    principal: [
      { to: '/cliente/mi-prestamo', label: 'Inicio', icono: House, barra: true },
      { to: '/cliente/historial', label: 'Historial', icono: ReceiptText, barra: true },
    ],
  },
};

/**
 * Navegación del rol del usuario, con los enlaces de cuenta armados.
 * @param {string} rol - Rol de la sesión (sin rol conocido, el del cliente)
 * @returns {{ subtitulo: string, principal: Array, nuevo?: Object, cuenta: Array }} Navegación del rol
 */
export function navegacionDe(rol) {
  const { cuenta, ...resto } = NAVEGACION[rol] || NAVEGACION.CLIENTE;
  return {
    ...resto,
    cuenta: [
      { to: `${cuenta}/perfil`, label: 'Perfil', icono: User },
      { to: `${cuenta}/cambiar-password`, label: 'Cambiar contraseña', icono: Lock },
    ],
  };
}
