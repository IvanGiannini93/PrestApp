import { useEffect, useState } from 'react';
import { useNavigate, Navigate } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import { login } from '../api/authApi';
import { getPrestamistaPublico } from '../api/prestamistaApi';
import { SLUG_PLATAFORMA, slugDelPrestamista, slugExplicito } from '../utils/prestamista';
import { rutaInicial, sesionDesdeRespuesta } from '../utils/session';
import logoBanner from '../resources/logos/logo.png';
import Alerta from '../components/common/Alerta';
import Button from '../components/common/Button';
import Input from '../components/common/Input';
import { mensajeDeError } from '../utils/respuestas';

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
  // Prestamista del subdominio o, en desarrollo, de /login?prestamista=<slug> (admin = panel de plataforma).
  const [slug] = useState(slugDelPrestamista);
  const [prestamista, setPrestamista] = useState(null);
  const [errorPrestamista, setErrorPrestamista] = useState('');

  useEffect(() => {
    if (!slug || slug === SLUG_PLATAFORMA) {
      return;
    }
    getPrestamistaPublico(slug)
      .then((response) => {
        const datos = response.data.data;
        setPrestamista(datos);
        if (datos.estado === 'SUSPENDIDO') {
          setErrorPrestamista(`${datos.nombre} está suspendido: por ahora no se puede ingresar.`);
        }
      })
      .catch((err) =>
        setErrorPrestamista(
          err.response?.status === 404
            ? `No existe el prestamista "${slug}". Revisá la dirección.`
            : 'No se pudo verificar el prestamista. Probá de nuevo en un momento.'
        )
      );
  }, [slug]);

  // Si ya está logueado, redirigir a su pantalla inicial
  if (isAuthenticated && user) {
    return <Navigate to={rutaInicial(user)} replace />;
  }

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      const response = await login(username, password, slugExplicito());
      const sesion = sesionDesdeRespuesta(response.data.data);
      authLogin(sesion.token, sesion.user);
      navigate(rutaInicial(sesion.user), { replace: true });
    } catch (err) {
      setError(mensajeDeError(err, 'Error al iniciar sesión'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-gradient-to-br from-primary-50 to-gray-100 px-4">
      <div className="max-w-sm w-full p-8 bg-white rounded-2xl shadow-xl border border-gray-100">
        <div className="text-center mb-6">
          <img src={logoBanner} alt="PrestApp" className="w-44 mx-auto mb-3" />
          {slug === SLUG_PLATAFORMA ? (
            <p className="text-sm font-medium text-texto-secundario">Panel de la plataforma</p>
          ) : prestamista ? (
            <p className="text-base font-semibold text-texto">{prestamista.nombre}</p>
          ) : (
            <p className="text-sm text-texto-secundario">Gestión y seguimiento de préstamos</p>
          )}
        </div>

        <form onSubmit={handleSubmit} className="space-y-5">
          {errorPrestamista && <Alerta tipo="error">{errorPrestamista}</Alerta>}
          {error && <Alerta tipo="error">{error}</Alerta>}

          <Input
            label="Usuario"
            id="username"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            placeholder="Ingrese su usuario"
            required
            autoComplete="username"
          />

          <div>
            <Input
              label="Contraseña"
              id="password"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Ingrese su contraseña"
              required
              autoComplete="current-password"
            />
            <a href="/recuperar-password" className="inline-block mt-2 text-apoyo text-marca hover:underline">
              ¿Olvidaste tu contraseña?
            </a>
          </div>

          <Button type="submit" size="lg" cargando={loading} disabled={!!errorPrestamista} className="w-full">
            {loading ? 'Ingresando...' : 'Iniciar Sesión'}
          </Button>
        </form>
      </div>
    </div>
  );
}

export default LoginPage;
