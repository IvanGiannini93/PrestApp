import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import Input from '../components/common/Input';
import Button from '../components/common/Button';
import { aceptarInvitacion, verInvitacion } from '../api/invitacionApi';
import { useAuth } from '../hooks/useAuth';
import { rutaInicial, sesionDesdeRespuesta } from '../utils/session';
import logoBanner from '../resources/logos/logo.png';

/**
 * Primer ingreso por invitación (`/invitacion/:token`): el cliente ve de qué prestamista es, elige su contraseña y
 * entra. El enlace sirve una sola vez y vence.
 */
function InvitacionPage() {
  const { token } = useParams();
  const { login } = useAuth();
  const navigate = useNavigate();
  const [invitacion, setInvitacion] = useState(null);
  const [cargando, setCargando] = useState(true);
  const [password, setPassword] = useState('');
  const [confirmacion, setConfirmacion] = useState('');
  const [error, setError] = useState('');
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    verInvitacion(token)
      .then((response) => setInvitacion(response.data.data))
      .catch((err) => setError(err.response?.data?.message || 'No se pudo abrir la invitación'))
      .finally(() => setCargando(false));
  }, [token]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (password.length < 6) {
      setError('La contraseña debe tener al menos 6 caracteres');
      return;
    }
    if (password !== confirmacion) {
      setError('Las contraseñas no coinciden');
      return;
    }
    setEnviando(true);
    try {
      const response = await aceptarInvitacion(token, password);
      const sesion = sesionDesdeRespuesta(response.data.data);
      login(sesion.token, sesion.user);
      navigate(rutaInicial(sesion.user), { replace: true });
    } catch (err) {
      setError(err.response?.data?.message || 'No se pudo completar el ingreso');
      setEnviando(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-gray-50 px-4">
      <div className="max-w-sm w-full p-8 bg-white rounded-xl shadow-lg">
        <div className="text-center mb-6">
          <img src={logoBanner} alt="PrestApp" className="w-32 mx-auto mb-2" />
          <h2 className="text-lg font-bold text-gray-800">
            {invitacion ? invitacion.prestamistaNombre : 'Invitación'}
          </h2>
        </div>

        {cargando && <p className="text-sm text-gray-500 text-center">Cargando…</p>}

        {error && (
          <div className="mb-4 bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded text-sm">{error}</div>
        )}

        {!cargando && !invitacion && (
          <button
            type="button"
            onClick={() => navigate('/login')}
            className="w-full text-sm text-primary-600 hover:underline"
          >
            Ir al login
          </button>
        )}

        {invitacion && (
          <form onSubmit={handleSubmit} className="space-y-4">
            <p className="text-sm text-gray-600">
              Hola{invitacion.nombre ? `, ${invitacion.nombre}` : ''}. Elegí tu contraseña para consultar tus préstamos.
              Tu usuario es <span className="font-medium">{invitacion.username}</span>.
            </p>
            <Input
              label="Contraseña"
              id="password"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              autoComplete="new-password"
              required
            />
            <Input
              label="Repetí la contraseña"
              id="confirmacion"
              type="password"
              value={confirmacion}
              onChange={(e) => setConfirmacion(e.target.value)}
              autoComplete="new-password"
              required
            />
            <Button type="submit" disabled={enviando} className="w-full">
              {enviando ? 'Ingresando…' : 'Entrar'}
            </Button>
          </form>
        )}
      </div>
    </div>
  );
}

export default InvitacionPage;
