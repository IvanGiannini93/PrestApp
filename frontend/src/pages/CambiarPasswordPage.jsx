import { useState } from 'react';
import Input from '../components/common/Input';
import Button from '../components/common/Button';
import { useNavigate } from 'react-router-dom';
import api from '../api/axiosConfig';
import { useAuth } from '../hooks/useAuth';
import { rutaInicial, sesionDesdeRespuesta } from '../utils/session';

/**
 * Página para cambiar la contraseña del usuario.
 * @param {Object} props
 * @param {boolean} [props.obligatorio] - Cambio forzado del primer login: pantalla sin menú y redirige al terminar
 */
function CambiarPasswordPage({ obligatorio = false }) {
  const { login: authLogin } = useAuth();
  const navigate = useNavigate();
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

    if (form.newPassword !== form.confirmPassword) {
      setError('Las contraseñas nuevas no coinciden');
      return;
    }

    if (form.newPassword.length < 6) {
      setError('La nueva contraseña debe tener al menos 6 caracteres');
      return;
    }

    setLoading(true);
    try {
      const response = await api.patch('/auth/cambiar-password', {
        currentPassword: form.currentPassword,
        newPassword: form.newPassword,
      });
      // El backend devuelve una sesión nueva: el token anterior podía tener el cambio pendiente.
      const sesion = sesionDesdeRespuesta(response.data.data);
      authLogin(sesion.token, sesion.user);
      setForm({ currentPassword: '', newPassword: '', confirmPassword: '' });
      if (obligatorio) {
        navigate(rutaInicial(sesion.user), { replace: true });
        return;
      }
      setSuccess('Contraseña actualizada exitosamente');
    } catch (err) {
      setError(err.response?.data?.message || 'Error al cambiar la contraseña');
    } finally {
      setLoading(false);
    }
  };

  const contenido = (
    <>
      <h2 className="text-2xl font-bold text-gray-800 mb-6">
        {obligatorio ? 'Elegí tu contraseña' : 'Cambiar Contraseña'}
      </h2>
      {obligatorio && (
        <p className="text-sm text-gray-600 mb-4 max-w-md">
          Estás usando una contraseña temporal. Para continuar, ingresala y elegí una nueva.
        </p>
      )}
      <div className="bg-white rounded-lg shadow p-6 max-w-md">
        <form onSubmit={handleSubmit} className="space-y-4">
          {error && (
            <div className="bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded text-sm">
              {error}
            </div>
          )}
          {success && (
            <div className="bg-green-50 border border-green-200 text-green-700 px-4 py-3 rounded text-sm">
              {success}
            </div>
          )}

          <Input
            label={obligatorio ? 'Contraseña temporal (la del mail)' : 'Contraseña actual'}
            id="currentPassword"
            type="password"
            value={form.currentPassword}
            onChange={handleChange('currentPassword')}
            required
          />
          <Input
            label="Nueva contraseña"
            id="newPassword"
            type="password"
            value={form.newPassword}
            onChange={handleChange('newPassword')}
            required
          />
          <Input
            label="Confirmar nueva contraseña"
            id="confirmPassword"
            type="password"
            value={form.confirmPassword}
            onChange={handleChange('confirmPassword')}
            required
          />

          <Button type="submit" disabled={loading} className="w-full">
            {loading ? 'Actualizando...' : 'Cambiar Contraseña'}
          </Button>
        </form>
      </div>
    </>
  );

  if (obligatorio) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gradient-to-br from-primary-50 to-gray-100 px-4">
        <div className="w-full max-w-md">{contenido}</div>
      </div>
    );
  }
  return <div>{contenido}</div>;
}

export default CambiarPasswordPage;
