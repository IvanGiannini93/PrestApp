import { useState } from 'react';
import { useNavigate, Navigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import { login } from '../api/authApi';
import { rutaInicial, sesionDesdeRespuesta } from '../utils/session';
import logoBanner from '../resources/logos/logo.png';

/**
 * Página de login.
 * Formulario de autenticación para administradores y clientes.
 * Si ya está logueado, redirige al dashboard correspondiente.
 */
function LoginPage() {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const { login: authLogin, isAuthenticated, user } = useAuth();
  const navigate = useNavigate();
  // Sin subdominio (desarrollo), el prestamista va en la URL: /login?prestamista=<slug> (admin = panel de plataforma).
  const [searchParams] = useSearchParams();
  const prestamista = searchParams.get('prestamista') || undefined;

  // Si ya está logueado, redirigir a su pantalla inicial
  if (isAuthenticated && user) {
    return <Navigate to={rutaInicial(user)} replace />;
  }

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      const response = await login(username, password, prestamista);
      const sesion = sesionDesdeRespuesta(response.data.data);
      authLogin(sesion.token, sesion.user);
      navigate(rutaInicial(sesion.user), { replace: true });
    } catch (err) {
      setError(err.response?.data?.message || 'Error al iniciar sesión');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-gradient-to-br from-primary-50 to-gray-100 px-4">
      <div className="max-w-sm w-full p-8 bg-white rounded-2xl shadow-xl border border-gray-100">
        <div className="text-center mb-6">
          <img src={logoBanner} alt="PrestApp" className="w-44 mx-auto mb-3" />
          <p className="text-sm text-gray-400">Gestión y seguimiento de préstamos</p>
        </div>

        <form onSubmit={handleSubmit} className="space-y-5">
          {error && (
            <div className="bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded text-sm">
              <p>{error}</p>
              <a href="/recuperar-password" className="text-red-800 underline text-xs mt-1 inline-block">
                ¿Olvidaste tu contraseña?
              </a>
            </div>
          )}

          <div>
            <label htmlFor="username" className="block text-sm font-medium text-gray-700 mb-1">
              Usuario
            </label>
            <input
              id="username"
              type="text"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              className="w-full px-3 py-2.5 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 focus:border-transparent"
              placeholder="Ingrese su usuario"
              required
              autoComplete="username"
            />
          </div>

          <div>
            <label htmlFor="password" className="block text-sm font-medium text-gray-700 mb-1">
              Contraseña
            </label>
            <input
              id="password"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full px-3 py-2.5 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 focus:border-transparent"
              placeholder="Ingrese su contraseña"
              required
              autoComplete="current-password"
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full py-2.5 px-4 bg-primary-600 hover:bg-primary-700 text-white font-medium rounded-lg transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
          >
            {loading ? 'Ingresando...' : 'Iniciar Sesión'}
          </button>
        </form>
      </div>
    </div>
  );
}

export default LoginPage;
