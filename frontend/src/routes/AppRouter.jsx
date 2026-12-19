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
import PrestamosPage from '../pages/admin/PrestamosPage';
import ReportesPage from '../pages/admin/ReportesPage';
import ConfiguracionPage from '../pages/admin/ConfiguracionPage';
import MiPrestamoPage from '../pages/cliente/MiPrestamoPage';
import MiHistorialPage from '../pages/cliente/MiHistorialPage';
import PrestamistasPage from '../pages/plataforma/PrestamistasPage';
import PerfilPage from '../pages/PerfilPage';
import CambiarPasswordPage from '../pages/CambiarPasswordPage';

// Catálogo de componentes: solo en desarrollo (no entra al build de producción).
const UiPage = import.meta.env.DEV ? lazy(() => import('../pages/UiPage')) : null;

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

      {/* Rutas Plataforma (SUPERADMIN) */}
      <Route
        path="/plataforma/prestamistas"
        element={
          <SuperadminRoute>
            <Layout>
              <PrestamistasPage />
            </Layout>
          </SuperadminRoute>
        }
      />
      <Route
        path="/plataforma/perfil"
        element={
          <SuperadminRoute>
            <Layout>
              <PerfilPage />
            </Layout>
          </SuperadminRoute>
        }
      />
      <Route
        path="/plataforma/cambiar-password"
        element={
          <SuperadminRoute>
            <Layout>
              <CambiarPasswordPage />
            </Layout>
          </SuperadminRoute>
        }
      />

      {/* Rutas Admin */}
      <Route
        path="/admin/dashboard"
        element={
          <AdminRoute>
            <Layout>
              <DashboardPage />
            </Layout>
          </AdminRoute>
        }
      />
      <Route
        path="/admin/clientes"
        element={
          <AdminRoute>
            <Layout>
              <ClientesPage />
            </Layout>
          </AdminRoute>
        }
      />
      <Route
        path="/admin/prestamos"
        element={
          <AdminRoute>
            <Layout>
              <PrestamosPage />
            </Layout>
          </AdminRoute>
        }
      />
      <Route
        path="/admin/reportes"
        element={
          <AdminRoute>
            <Layout>
              <ReportesPage />
            </Layout>
          </AdminRoute>
        }
      />
      <Route
        path="/admin/configuracion"
        element={
          <AdminRoute>
            <Layout>
              <ConfiguracionPage />
            </Layout>
          </AdminRoute>
        }
      />
      <Route
        path="/admin/perfil"
        element={
          <AdminRoute>
            <Layout>
              <PerfilPage />
            </Layout>
          </AdminRoute>
        }
      />
      <Route
        path="/admin/cambiar-password"
        element={
          <AdminRoute>
            <Layout>
              <CambiarPasswordPage />
            </Layout>
          </AdminRoute>
        }
      />

      {/* Rutas Cliente */}
      <Route
        path="/cliente/mi-prestamo"
        element={
          <ClienteRoute>
            <Layout>
              <MiPrestamoPage />
            </Layout>
          </ClienteRoute>
        }
      />
      <Route
        path="/cliente/historial"
        element={
          <ClienteRoute>
            <Layout>
              <MiHistorialPage />
            </Layout>
          </ClienteRoute>
        }
      />
      <Route
        path="/cliente/perfil"
        element={
          <ClienteRoute>
            <Layout>
              <PerfilPage />
            </Layout>
          </ClienteRoute>
        }
      />
      <Route
        path="/cliente/cambiar-password"
        element={
          <ClienteRoute>
            <Layout>
              <CambiarPasswordPage />
            </Layout>
          </ClienteRoute>
        }
      />

      {/* Redirect */}
      <Route path="*" element={<Navigate to="/login" replace />} />
    </Routes>
  );
}

export default AppRouter;
