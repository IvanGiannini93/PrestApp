import { lazy, Suspense } from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import LoginPage from '../pages/LoginPage';
import InvitacionPage from '../pages/InvitacionPage';
import RecuperarPasswordPage from '../pages/RecuperarPasswordPage';
import AdminRoute from './AdminRoute';
import SuperadminRoute from './SuperadminRoute';
import ClienteRoute from './ClienteRoute';
import CambioPasswordRoute from './CambioPasswordRoute';
import Layout from '../components/common/Layout';
import DashboardPage from '../pages/admin/DashboardPage';
import ClientesPage from '../pages/admin/ClientesPage';
import ClienteFichaPage from '../pages/admin/ClienteFichaPage';
import PrestamosPage from '../pages/admin/PrestamosPage';
import PrestamoDetallePage from '../pages/admin/PrestamoDetallePage';
import ReportesPage from '../pages/admin/ReportesPage';
import ConfiguracionPage from '../pages/admin/ConfiguracionPage';
import MiPrestamoPage from '../pages/cliente/MiPrestamoPage';
import MisPagosPage from '../pages/cliente/MisPagosPage';
import PrestamistasPage from '../pages/plataforma/PrestamistasPage';
import CuentaPage from '../pages/CuentaPage';
import CambiarPasswordPage from '../pages/CambiarPasswordPage';

// Catálogo de componentes: solo en desarrollo (no entra al build de producción).
const UiPage = import.meta.env.DEV ? lazy(() => import('../pages/UiPage')) : null;

/** Pantallas con sesión: cada una con la guardia de su rol y el Layout. */
const RUTAS_CON_SESION = [
  { path: '/plataforma/prestamistas', Guardia: SuperadminRoute, Pagina: PrestamistasPage },
  { path: '/plataforma/cuenta', Guardia: SuperadminRoute, Pagina: CuentaPage },
  { path: '/plataforma/cambiar-password', Guardia: SuperadminRoute, Pagina: CambiarPasswordPage },
  { path: '/admin/dashboard', Guardia: AdminRoute, Pagina: DashboardPage },
  { path: '/admin/clientes', Guardia: AdminRoute, Pagina: ClientesPage },
  { path: '/admin/clientes/:id', Guardia: AdminRoute, Pagina: ClienteFichaPage },
  { path: '/admin/prestamos', Guardia: AdminRoute, Pagina: PrestamosPage },
  { path: '/admin/prestamos/:id', Guardia: AdminRoute, Pagina: PrestamoDetallePage },
  { path: '/admin/reportes', Guardia: AdminRoute, Pagina: ReportesPage },
  { path: '/admin/configuracion', Guardia: AdminRoute, Pagina: ConfiguracionPage },
  { path: '/admin/cuenta', Guardia: AdminRoute, Pagina: CuentaPage },
  { path: '/admin/cambiar-password', Guardia: AdminRoute, Pagina: CambiarPasswordPage },
  { path: '/cliente/mi-prestamo', Guardia: ClienteRoute, Pagina: MiPrestamoPage },
  { path: '/cliente/pagos', Guardia: ClienteRoute, Pagina: MisPagosPage },
  { path: '/cliente/cuenta', Guardia: ClienteRoute, Pagina: CuentaPage },
  { path: '/cliente/cambiar-password', Guardia: ClienteRoute, Pagina: CambiarPasswordPage },
];

/**
 * Router principal de la aplicación.
 * Define las rutas públicas y protegidas por rol.
 */
function AppRouter() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/recuperar-password" element={<RecuperarPasswordPage />} />
      <Route path="/invitacion/:token" element={<InvitacionPage />} />
      {UiPage && (
        <Route
          path="/ui"
          element={
            <Suspense fallback={null}>
              <UiPage />
            </Suspense>
          }
        />
      )}
      <Route
        path="/cambiar-password-inicial"
        element={
          <CambioPasswordRoute>
            <CambiarPasswordPage obligatorio />
          </CambioPasswordRoute>
        }
      />

      {/* Perfil pasó a ser Cuenta e Historial a Pagos: los enlaces viejos siguen andando. */}
      <Route path="/cliente/historial" element={<Navigate to="/cliente/pagos" replace />} />
      {['plataforma', 'admin', 'cliente'].map((rol) => (
        <Route key={rol} path={`/${rol}/perfil`} element={<Navigate to={`/${rol}/cuenta`} replace />} />
      ))}
      {RUTAS_CON_SESION.map(({ path, Guardia, Pagina }) => (
        <Route
          key={path}
          path={path}
          element={
            <Guardia>
              <Layout>
                <Pagina />
              </Layout>
            </Guardia>
          }
        />
      ))}

      {/* Redirect */}
      <Route path="*" element={<Navigate to="/login" replace />} />
    </Routes>
  );
}

export default AppRouter;
