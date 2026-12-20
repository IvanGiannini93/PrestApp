import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import Input from '../components/common/Input';
import Button from '../components/common/Button';
import Alerta from '../components/common/Alerta';
import PantallaPublica from '../components/common/PantallaPublica';
import { cambiarPassword } from '../api/authApi';
import { useAuth } from '../hooks/useAuth';
import { rutaInicial, sesionDesdeRespuesta } from '../utils/session';
import { mensajeDeError } from '../utils/respuestas';
import { AYUDA_CONTRASENA, validarContrasenaNueva } from '../utils/validators';
import { contrasenaTemporal, olvidarTemporal } from '../utils/contrasenaTemporal';

/**
 * Cambio de contraseña. En el primer ingreso (`obligatorio`) es una pantalla sin menú que no vuelve a pedir la
 * contraseña temporal recién usada (si se recargó la página, sí la pide) y al terminar va a la pantalla inicial.
 * @param {Object} props
 * @param {boolean} [props.obligatorio] - Cambio forzado del primer login
 */
function CambiarPasswordPage({ obligatorio = false }) {
  const { login: authLogin, user } = useAuth();
  const navigate = useNavigate();
  const [temporal] = useState(() => (obligatorio ? contrasenaTemporal() : null));
  const [form, setForm] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' });
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [loading, setLoading] = useState(false);

  const handleChange = (field) => (e) => {
    setForm({ ...form, [field]: e.target.value });
    setError('');
    setSuccess('');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    const invalida = validarContrasenaNueva(form.newPassword, form.confirmPassword);
    if (invalida) {
      setError(invalida);
      return;
    }
    setLoading(true);
    try {
      const response = await cambiarPassword(temporal ?? form.currentPassword, form.newPassword);
      olvidarTemporal();
      // El backend devuelve una sesión nueva: el token anterior podía tener el cambio pendiente.
      const sesion = sesionDesdeRespuesta(response.data.data);
      authLogin(sesion.token, sesion.user);
      setForm({ currentPassword: '', newPassword: '', confirmPassword: '' });
      if (obligatorio) {
        navigate(rutaInicial(sesion.user), { replace: true });
        return;
      }
      setSuccess('Cambiaste tu contraseña');
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo cambiar la contraseña'));
    } finally {
      setLoading(false);
    }
  };

  const formulario = (
    <form onSubmit={handleSubmit} className="space-y-4">
      {error && <Alerta tipo="error">{error}</Alerta>}
      {success && <Alerta tipo="exito">{success}</Alerta>}
      {!temporal && (
        <Input
          label={obligatorio ? 'Contraseña temporal (la del mail)' : 'Contraseña actual'}
          id="currentPassword"
          type="password"
          value={form.currentPassword}
          onChange={handleChange('currentPassword')}
          autoComplete="current-password"
          required
        />
      )}
      <Input
        label="Contraseña nueva"
        id="newPassword"
        type="password"
        ayuda={AYUDA_CONTRASENA}
        value={form.newPassword}
        onChange={handleChange('newPassword')}
        autoComplete="new-password"
        required
      />
      <Input
        label="Repetí la contraseña"
        id="confirmPassword"
        type="password"
        value={form.confirmPassword}
        onChange={handleChange('confirmPassword')}
        autoComplete="new-password"
        required
      />
      <Button type="submit" size="lg" cargando={loading} className="w-full">
        {obligatorio ? 'Guardar y entrar' : 'Cambiar contraseña'}
      </Button>
    </form>
  );

  if (obligatorio) {
    return (
      <PantallaPublica titulo="Elegí tu contraseña" marca={user?.prestamista}>
        <p className="text-apoyo text-texto-secundario mb-4">
          {temporal
            ? 'Entraste con la contraseña temporal del mail. Elegí una tuya para seguir.'
            : 'Estás usando una contraseña temporal. Escribila y elegí una tuya para seguir.'}
        </p>
        {formulario}
      </PantallaPublica>
    );
  }
  return (
    <div className="max-w-md space-y-4">
      <h1 className="text-titulo text-texto">Cambiar contraseña</h1>
      <div className="bg-superficie border border-borde rounded-tarjeta p-5">{formulario}</div>
    </div>
  );
}

export default CambiarPasswordPage;
