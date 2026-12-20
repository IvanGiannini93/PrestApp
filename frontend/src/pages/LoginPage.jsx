import { useEffect, useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import { login } from '../api/authApi';
import { getPrestamistaPublico } from '../api/prestamistaApi';
import { SLUG_PLATAFORMA, slugDelPrestamista, slugExplicito } from '../utils/prestamista';
import { rutaInicial, sesionDesdeRespuesta } from '../utils/session';
import PantallaPublica from '../components/common/PantallaPublica';
import Alerta from '../components/common/Alerta';
import Button from '../components/common/Button';
import Input from '../components/common/Input';
import { mensajeDeError } from '../utils/respuestas';
import { guardarTemporal } from '../utils/contrasenaTemporal';
import { aplicarColorDeMarca } from '../utils/colorDeMarca';

/**
 * Login de los tres roles, con la marca del prestamista. «Olvidé mi contraseña» está siempre a la vista y lleva el
 * usuario escrito; al volver de la recuperación, confirma el cambio con el usuario precargado. Toma el color del
 * prestamista; si la dirección no corresponde a ninguno, lo dice en vez de mostrar el formulario.
 * Si ya hay sesión, va a la pantalla inicial del rol.
 */
function LoginPage() {
  const { state } = useLocation();
  const [username, setUsername] = useState(state?.usuario || '');
  const [aviso] = useState(state?.aviso || '');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const { login: authLogin, isAuthenticated, user } = useAuth();
  const navigate = useNavigate();
  // Prestamista del subdominio o, en desarrollo, de /login?prestamista=<slug> (admin = panel de plataforma).
  const [slug] = useState(slugDelPrestamista);
  const [prestamista, setPrestamista] = useState(null);
  const [errorPrestamista, setErrorPrestamista] = useState('');
  const [noExiste, setNoExiste] = useState(false);

  // El aviso de la recuperación se muestra una vez: se saca del historial para que no vuelva al recargar.
  useEffect(() => {
    if (state?.aviso) navigate('.', { replace: true, state: null });
  }, [state, navigate]);

  useEffect(() => {
    if (!slug || slug === SLUG_PLATAFORMA) {
      return;
    }
    getPrestamistaPublico(slug)
      .then((response) => {
        const datos = response.data.data;
        setPrestamista(datos);
        aplicarColorDeMarca(datos.color);
        if (datos.estado === 'SUSPENDIDO') {
          setErrorPrestamista(`${datos.nombre} está suspendido: por ahora no se puede ingresar.`);
        }
      })
      .catch((err) => {
        if (err.response?.status === 404) setNoExiste(true);
        else setErrorPrestamista('No se pudo verificar el prestamista. Probá de nuevo en un momento.');
      });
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
      // Con una contraseña temporal, el cambio obligatorio no la vuelve a pedir (queda solo en memoria).
      if (sesion.user.debeCambiarPassword) guardarTemporal(password);
      authLogin(sesion.token, sesion.user);
      navigate(rutaInicial(sesion.user), { replace: true });
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo entrar. Probá de nuevo.'));
    } finally {
      setLoading(false);
    }
  };

  if (noExiste) {
    return (
      <PantallaPublica titulo="No encontramos este prestamista">
        <p className="text-cuerpo text-texto-secundario text-center">
          La dirección <span className="font-medium text-texto">{slug}</span> no corresponde a ningún prestamista.
          Revisá que esté bien escrita o pedile el enlace a quien te da los préstamos.
        </p>
      </PantallaPublica>
    );
  }

  const titulo =
    slug === SLUG_PLATAFORMA
      ? 'Panel de la plataforma'
      : prestamista
        ? 'Entrá a tu cuenta'
        : 'Gestión y seguimiento de préstamos';

  return (
    <PantallaPublica titulo={titulo} marca={prestamista?.nombre} logo={prestamista?.logo}>
      <form onSubmit={handleSubmit} className="space-y-5">
        {aviso && <Alerta tipo="exito">{aviso}</Alerta>}
        {errorPrestamista && <Alerta tipo="error">{errorPrestamista}</Alerta>}
        {error && <Alerta tipo="error">{error}</Alerta>}

        <Input
          label="Email o usuario"
          id="username"
          value={username}
          onChange={(e) => setUsername(e.target.value)}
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
            required
            autoComplete="current-password"
          />
          <Link
            to="/recuperar-password"
            state={{ usuario: username }}
            className="inline-flex min-h-11 items-center text-apoyo font-medium text-marca hover:underline"
          >
            Olvidé mi contraseña
          </Link>
        </div>

        <Button type="submit" size="lg" cargando={loading} disabled={!!errorPrestamista} className="w-full">
          Entrar
        </Button>
      </form>
    </PantallaPublica>
  );
}

export default LoginPage;
