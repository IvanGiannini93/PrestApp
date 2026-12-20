import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import Input from '../components/common/Input';
import Button from '../components/common/Button';
import { recuperarPassword, resetearPassword } from '../api/authApi';
import PantallaPublica from '../components/common/PantallaPublica';
import { slugExplicito } from '../utils/prestamista';
import Alerta from '../components/common/Alerta';
import { mensajeDeError } from '../utils/respuestas';
import { AYUDA_CONTRASENA, validarContrasenaNueva } from '../utils/validators';
import {
  borrarEnlaceDeLaBarra,
  datosDelEnlace,
  olvidarPedido,
  pedidoReciente,
  recordarPedido,
} from '../utils/recuperacion';

/**
 * Recuperación de contraseña. Paso 1: pedir el código por mail. Paso 2: escribir el código y la contraseña nueva.
 * Con el botón del mail (código y usuario en el enlace) es un solo paso: solo se elige la contraseña nueva. Si no,
 * se entra con el usuario precargado (desde el login, o si el pedido fue en este dispositivo) y se puede ir directo
 * al paso 2 con «Ya tengo un código». Al terminar, el login confirma el cambio.
 */
function RecuperarPasswordPage() {
  const navigate = useNavigate();
  const { state } = useLocation();
  const reciente = pedidoReciente();
  const [delEnlace] = useState(() => datosDelEnlace());
  const [directo, setDirecto] = useState(!!delEnlace);
  const [step, setStep] = useState(delEnlace || (reciente && !state?.usuario) ? 2 : 1);
  const [username, setUsername] = useState(delEnlace?.usuario || state?.usuario || reciente || '');
  const [token, setToken] = useState(delEnlace?.codigo || '');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [enviado, setEnviado] = useState(false);
  const [loading, setLoading] = useState(false);

  // El código no queda a la vista ni en el historial.
  useEffect(() => {
    if (delEnlace) borrarEnlaceDeLaBarra();
  }, [delEnlace]);

  const irA = (paso) => {
    setDirecto(false);
    setError('');
    setEnviado(false);
    setStep(paso);
  };

  const handleSolicitarCodigo = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await recuperarPassword(username, slugExplicito());
      recordarPedido(username);
      setEnviado(true);
      setStep(2);
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo pedir el código'));
    } finally {
      setLoading(false);
    }
  };

  const handleResetear = async (e) => {
    e.preventDefault();
    setError('');
    const invalida = validarContrasenaNueva(newPassword, confirmPassword);
    if (invalida) {
      setError(invalida);
      return;
    }
    setLoading(true);
    try {
      await resetearPassword(username, token.trim().toUpperCase(), newPassword, slugExplicito());
      olvidarPedido();
      navigate('/login', {
        replace: true,
        state: { usuario: username, aviso: 'Cambiaste tu contraseña. Entrá con la nueva.' },
      });
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo cambiar la contraseña'));
      // Si el código del enlace venció o ya se usó, se muestran los campos y «pedir otro código» queda a la vista.
      setDirecto(false);
    } finally {
      setLoading(false);
    }
  };

  const campoUsuario = (
    <Input
      label="Email o usuario"
      id="username"
      value={username}
      onChange={(e) => setUsername(e.target.value)}
      autoComplete="username"
      required
    />
  );

  return (
    <PantallaPublica titulo="Recuperar contraseña">
      {error && (
        <Alerta tipo="error" className="mb-4">
          {error}
        </Alerta>
      )}

      {step === 1 && (
        <form onSubmit={handleSolicitarCodigo} className="space-y-4">
          <p className="text-apoyo text-texto-secundario">
            Escribí tu email o usuario y te mandamos un código por mail para elegir una contraseña nueva.
          </p>
          {campoUsuario}
          <Button type="submit" size="lg" cargando={loading} className="w-full">
            Mandarme el código
          </Button>
          <Button variant="texto" onClick={() => irA(2)} className="w-full">
            Ya tengo un código
          </Button>
          <Link to="/login" className="flex min-h-11 items-center justify-center text-apoyo text-marca hover:underline">
            Volver a entrar
          </Link>
        </form>
      )}

      {step === 2 && (
        <form onSubmit={handleResetear} className="space-y-4">
          {directo ? (
            <p className="text-apoyo text-texto-secundario">
              Elegí tu contraseña nueva para <span className="text-texto break-words">{username}</span>.
            </p>
          ) : enviado ? (
            <Alerta tipo="exito">
              Si {username} tiene cuenta, te llegó un mail con un código de 8 caracteres. Puede tardar unos minutos.
            </Alerta>
          ) : (
            <p className="text-apoyo text-texto-secundario">
              Escribí el código de 8 caracteres que te llegó por mail y tu contraseña nueva.
            </p>
          )}
          {!directo && (
            <>
              {campoUsuario}
              <Input
                label="Código"
                id="token"
                value={token}
                onChange={(e) => setToken(e.target.value)}
                placeholder="ABCD2345"
                maxLength={8}
                autoComplete="one-time-code"
                autoCapitalize="characters"
                required
              />
            </>
          )}
          <Input
            label="Contraseña nueva"
            id="newPassword"
            ayuda={AYUDA_CONTRASENA}
            type="password"
            value={newPassword}
            onChange={(e) => setNewPassword(e.target.value)}
            autoComplete="new-password"
            required
          />
          <Input
            label="Repetí la contraseña"
            id="confirmPassword"
            type="password"
            value={confirmPassword}
            onChange={(e) => setConfirmPassword(e.target.value)}
            autoComplete="new-password"
            required
          />
          <Button type="submit" size="lg" cargando={loading} className="w-full">
            Cambiar contraseña
          </Button>
          <Button variant="texto" onClick={() => irA(1)} className="w-full">
            No me llegó: pedir otro código
          </Button>
        </form>
      )}
    </PantallaPublica>
  );
}

export default RecuperarPasswordPage;
