import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import Input from '../components/common/Input';
import Button from '../components/common/Button';
import { aceptarInvitacion, verInvitacion } from '../api/invitacionApi';
import { useAuth } from '../hooks/useAuth';
import { rutaInicial, sesionDesdeRespuesta } from '../utils/session';
import PantallaPublica from '../components/common/PantallaPublica';
import Alerta from '../components/common/Alerta';
import { mensajeDeError } from '../utils/respuestas';
import { AYUDA_CONTRASENA, validarContrasenaNueva } from '../utils/validators';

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
      .catch((err) => setError(mensajeDeError(err, 'No se pudo abrir la invitación')))
      .finally(() => setCargando(false));
  }, [token]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    const invalida = validarContrasenaNueva(password, confirmacion);
    if (invalida) {
      setError(invalida);
      return;
    }
    setEnviando(true);
    try {
      const response = await aceptarInvitacion(token, password);
      const sesion = sesionDesdeRespuesta(response.data.data);
      login(sesion.token, sesion.user);
      navigate(rutaInicial(sesion.user), { replace: true });
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo completar el ingreso'));
      setEnviando(false);
    }
  };

  return (
    <PantallaPublica titulo={invitacion ? 'Activá tu cuenta' : 'Invitación'} marca={invitacion?.prestamistaNombre}>
      {cargando && <p className="text-sm text-texto-secundario text-center">Cargando…</p>}

      {error && (
        <Alerta tipo="error" className="mb-4">
          {error}
        </Alerta>
      )}

      {!cargando && !invitacion && (
        <Button variant="texto" onClick={() => navigate('/login')} className="w-full">
          Ir al login
        </Button>
      )}

      {invitacion && (
        <form onSubmit={handleSubmit} className="space-y-4">
          <p className="text-sm text-texto-secundario">
            Hola{invitacion.nombre ? `, ${invitacion.nombre}` : ''}. Elegí tu contraseña para consultar tus préstamos.
            Tu usuario es <span className="font-medium">{invitacion.username}</span>.
          </p>
          <Input
            label="Contraseña"
            id="password"
            ayuda={AYUDA_CONTRASENA}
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
    </PantallaPublica>
  );
}

export default InvitacionPage;
