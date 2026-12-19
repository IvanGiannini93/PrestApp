import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import Input from '../components/common/Input';
import Button from '../components/common/Button';
import { recuperarPassword, resetearPassword } from '../api/authApi';
import PantallaPublica from '../components/common/PantallaPublica';
import { slugExplicito } from '../utils/prestamista';
import Alerta from '../components/common/Alerta';
import { mensajeDeError } from '../utils/respuestas';
import { validarContrasenaNueva } from '../utils/validators';

/**
 * Página de recuperación de contraseña.
 * Paso 1: solicitar código. Paso 2: ingresar código y nueva contraseña.
 */
function RecuperarPasswordPage() {
  const [step, setStep] = useState(1);
  const [username, setUsername] = useState('');
  const [token, setToken] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  const handleSolicitarCodigo = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await recuperarPassword(username, slugExplicito());
      setSuccess('Si el usuario existe, recibirás un código por email');
      setStep(2);
    } catch (err) {
      setError(mensajeDeError(err, 'Error al solicitar recuperación'));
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
      setSuccess('Contraseña restablecida exitosamente');
      setTimeout(() => navigate('/login'), 2000);
    } catch (err) {
      setError(mensajeDeError(err, 'Error al restablecer contraseña'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <PantallaPublica titulo="Recuperar Contraseña">
      {error && (
        <Alerta tipo="error" className="mb-4">
          {error}
        </Alerta>
      )}
      {success && (
        <Alerta tipo="exito" className="mb-4">
          {success}
        </Alerta>
      )}

      {step === 1 && (
        <form onSubmit={handleSolicitarCodigo} className="space-y-4">
          <p className="text-sm text-texto-secundario">
            Ingresá tu usuario y te enviaremos un código de recuperación por email.
          </p>
          <Input
            label="Usuario"
            id="username"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            placeholder="Tu usuario o email"
            required
          />
          <Button type="submit" disabled={loading} className="w-full">
            {loading ? 'Enviando...' : 'Enviar Código'}
          </Button>
          <button
            type="button"
            onClick={() => navigate('/login')}
            className="w-full text-sm text-primary-600 hover:underline"
          >
            Volver al login
          </button>
        </form>
      )}

      {step === 2 && (
        <form onSubmit={handleResetear} className="space-y-4">
          <p className="text-sm text-texto-secundario">
            Ingresá el código de 8 caracteres que recibiste por mail y tu nueva contraseña.
          </p>
          <Input
            label="Código de recuperación"
            id="token"
            value={token}
            onChange={(e) => setToken(e.target.value)}
            placeholder="ABCD2345"
            maxLength={8}
            autoComplete="one-time-code"
            required
          />
          <Input
            label="Nueva contraseña"
            id="newPassword"
            type="password"
            value={newPassword}
            onChange={(e) => setNewPassword(e.target.value)}
            required
          />
          <Input
            label="Confirmar contraseña"
            id="confirmPassword"
            type="password"
            value={confirmPassword}
            onChange={(e) => setConfirmPassword(e.target.value)}
            required
          />
          <Button type="submit" disabled={loading} className="w-full">
            {loading ? 'Restableciendo...' : 'Restablecer Contraseña'}
          </Button>
          <button
            type="button"
            onClick={() => setStep(1)}
            className="w-full text-sm text-texto-secundario hover:underline"
          >
            Volver a solicitar código
          </button>
        </form>
      )}
    </PantallaPublica>
  );
}

export default RecuperarPasswordPage;
