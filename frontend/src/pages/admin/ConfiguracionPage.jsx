import { useEffect, useState } from 'react';
import Input from '../../components/common/Input';
import Button from '../../components/common/Button';
import { useConfiguracion } from '../../hooks/useConfiguracion';
import { useAuth } from '../../hooks/useAuth';

/** Zonas horarias que se ofrecen en la lista (se puede escribir cualquier otra zona IANA). */
const ZONAS_SUGERIDAS = [
  'America/Argentina/Buenos_Aires',
  'America/Montevideo',
  'America/Santiago',
  'America/Asuncion',
  'America/La_Paz',
  'America/Lima',
  'America/Bogota',
  'America/Mexico_City',
  'Europe/Madrid',
];

/** Campos numéricos del formulario (se mandan como número). */
const NUMERICOS = [
  'montoMinimo',
  'montoMaximo',
  'tasaMinima',
  'tasaMaxima',
  'plazoMinimo',
  'plazoMaximo',
  'diasGraciaMaximo',
];

/**
 * Configuración del prestamista (admin): reglas de préstamo, zona horaria, nombre visible y firma de los mails.
 * Los cambios rigen desde el próximo préstamo.
 */
function ConfiguracionPage() {
  const { configuracion, loading, error, guardar } = useConfiguracion();
  const { user, login, token } = useAuth();
  const [form, setForm] = useState(null);
  const [guardando, setGuardando] = useState(false);
  const [mensaje, setMensaje] = useState({ tipo: '', texto: '' });

  useEffect(() => {
    if (configuracion) {
      setForm(Object.fromEntries(Object.entries(configuracion).map(([k, v]) => [k, v ?? ''])));
    }
  }, [configuracion]);

  const cambiar = (campo) => (e) => setForm({ ...form, [campo]: e.target.value });

  const handleSubmit = async (e) => {
    e.preventDefault();
    setGuardando(true);
    setMensaje({ tipo: '', texto: '' });
    const datos = { ...form };
    NUMERICOS.forEach((campo) => {
      datos[campo] = Number(datos[campo]);
    });
    try {
      const guardada = await guardar(datos);
      // El nombre visible se muestra en el encabezado: actualizarlo en la sesión.
      if (user && guardada.nombreVisible !== user.prestamista) {
        login(token, { ...user, prestamista: guardada.nombreVisible });
      }
      setMensaje({ tipo: 'ok', texto: 'Configuración guardada. Rige desde el próximo préstamo.' });
    } catch (err) {
      setMensaje({ tipo: 'error', texto: err.message });
    } finally {
      setGuardando(false);
    }
  };

  if (loading && !form) {
    return <p className="text-gray-500">Cargando...</p>;
  }
  if (error && !form) {
    return <div className="bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-lg text-sm">{error}</div>;
  }
  if (!form) {
    return null;
  }

  return (
    <div className="max-w-3xl">
      <h2 className="text-2xl font-bold text-gray-800 mb-6">Configuración</h2>

      {mensaje.texto && (
        <div
          className={`mb-4 px-4 py-3 rounded-lg text-sm border ${
            mensaje.tipo === 'ok'
              ? 'bg-green-50 border-green-200 text-green-700'
              : 'bg-red-50 border-red-200 text-red-700'
          }`}
        >
          {mensaje.texto}
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-6">
        <section className="bg-white rounded-xl shadow-sm border border-gray-100 p-6 space-y-4">
          <h3 className="font-semibold text-gray-700">Reglas de préstamo</h3>
          <div className="grid grid-cols-2 gap-4">
            <Input
              label="Monto mínimo ($)"
              type="number"
              step="0.01"
              min="0.01"
              value={form.montoMinimo}
              onChange={cambiar('montoMinimo')}
              required
            />
            <Input
              label="Monto máximo ($)"
              type="number"
              step="0.01"
              min="0.01"
              value={form.montoMaximo}
              onChange={cambiar('montoMaximo')}
              required
            />
            <Input
              label="Tasa mínima (%)"
              type="number"
              step="0.01"
              min="0.01"
              max="999.99"
              value={form.tasaMinima}
              onChange={cambiar('tasaMinima')}
              required
            />
            <Input
              label="Tasa máxima (%)"
              type="number"
              step="0.01"
              min="0.01"
              max="999.99"
              value={form.tasaMaxima}
              onChange={cambiar('tasaMaxima')}
              required
            />
            <Input
              label="Plazo mínimo (cuotas)"
              type="number"
              min="1"
              max="3650"
              value={form.plazoMinimo}
              onChange={cambiar('plazoMinimo')}
              required
            />
            <Input
              label="Plazo máximo (cuotas)"
              type="number"
              min="1"
              max="3650"
              value={form.plazoMaximo}
              onChange={cambiar('plazoMaximo')}
              required
            />
            <Input
              label="Días de gracia máximos"
              type="number"
              min="0"
              max="365"
              value={form.diasGraciaMaximo}
              onChange={cambiar('diasGraciaMaximo')}
              required
            />
          </div>
        </section>

        <section className="bg-white rounded-xl shadow-sm border border-gray-100 p-6 space-y-4">
          <h3 className="font-semibold text-gray-700">Zona horaria</h3>
          <div>
            <Input
              label="Zona (define el «hoy» de vencimientos, mora y recordatorios)"
              list="zonas-sugeridas"
              value={form.zonaHoraria}
              onChange={cambiar('zonaHoraria')}
              required
            />
            <datalist id="zonas-sugeridas">
              {ZONAS_SUGERIDAS.map((zona) => (
                <option key={zona} value={zona} />
              ))}
            </datalist>
          </div>
        </section>

        <section className="bg-white rounded-xl shadow-sm border border-gray-100 p-6 space-y-4">
          <h3 className="font-semibold text-gray-700">Mails</h3>
          <Input
            label="Nombre visible (remitente, asunto y encabezado)"
            value={form.nombreVisible}
            onChange={cambiar('nombreVisible')}
            maxLength={100}
            required
          />
          <div>
            <label htmlFor="firmaMails" className="block text-sm font-medium text-gray-700 mb-1">
              Firma de los mails
            </label>
            <textarea
              id="firmaMails"
              rows={3}
              value={form.firmaMails}
              onChange={cambiar('firmaMails')}
              maxLength={100}
              required
              className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-primary-500"
            />
          </div>
        </section>

        <div className="flex justify-end">
          <Button type="submit" disabled={guardando}>
            {guardando ? 'Guardando...' : 'Guardar configuración'}
          </Button>
        </div>
      </form>
    </div>
  );
}

export default ConfiguracionPage;
