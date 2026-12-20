import { useEffect, useState } from 'react';
import Input from '../../components/common/Input';
import Button from '../../components/common/Button';
import { useConfiguracion } from '../../hooks/useConfiguracion';
import { useAuth } from '../../hooks/useAuth';
import Alerta from '../../components/common/Alerta';
import Contenido from '../../components/common/Contenido';
import Esqueleto from '../../components/common/Esqueleto';
import { useAvisos } from '../../hooks/useAvisos';
import { useEnvioFormulario } from '../../hooks/useEnvioFormulario';
import { marcarConfiguracionRevisada } from '../../utils/primerosPasos';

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
/** Campo → palabras con que el backend lo nombra en sus errores (las más específicas primero). */
const CLAVES_DEL_SERVIDOR = {
  montoMinimo: ['monto mínimo'],
  montoMaximo: ['monto máximo'],
  tasaMinima: ['tasa mínima'],
  tasaMaxima: ['tasa máxima'],
  plazoMinimo: ['plazo mínimo'],
  plazoMaximo: ['plazo máximo'],
  diasGraciaMaximo: ['gracia'],
  zonaHoraria: ['zona'],
  nombreVisible: ['nombre visible'],
  firmaMails: ['firma'],
};

function ConfiguracionPage() {
  const { configuracion, error, recargar, guardar } = useConfiguracion();
  const { user, login, token } = useAuth();

  // Primer paso de la bienvenida: abrir esta pantalla ya cuenta como revisar montos y tasas.
  useEffect(() => {
    marcarConfiguracionRevisada(user?.prestamista);
  }, [user?.prestamista]);
  const [form, setForm] = useState(null);
  const [guardando, setGuardando] = useState(false);
  const { avisar } = useAvisos();
  const { errores, setErrores, errorGeneral, enviar } = useEnvioFormulario(
    CLAVES_DEL_SERVIDOR,
    'No se pudo guardar la configuración'
  );

  useEffect(() => {
    if (configuracion) {
      setForm(Object.fromEntries(Object.entries(configuracion).map(([k, v]) => [k, v ?? ''])));
    }
  }, [configuracion]);

  const cambiar = (campo) => (e) => {
    setForm({ ...form, [campo]: e.target.value });
    if (errores[campo]) setErrores({ ...errores, [campo]: null });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setGuardando(true);
    setErrores({});
    const datos = { ...form };
    NUMERICOS.forEach((campo) => {
      datos[campo] = Number(datos[campo]);
    });
    await enviar(async () => {
      const guardada = await guardar(datos);
      // El nombre visible se muestra en el encabezado: actualizarlo en la sesión.
      if (user && guardada.nombreVisible !== user.prestamista) {
        login(token, { ...user, prestamista: guardada.nombreVisible });
      }
      avisar('Guardaste la configuración. Rige desde el próximo préstamo.');
    });
    setGuardando(false);
  };

  if (!form) {
    return (
      <div className="max-w-3xl">
        <h2 className="text-2xl font-bold text-texto mb-6">Configuración</h2>
        <Contenido
          cargando={!error}
          error={error}
          onReintentar={recargar}
          esqueleto={<Esqueleto filas={3} alto="h-40" />}
        />
      </div>
    );
  }

  return (
    <div className="max-w-3xl">
      <h2 className="text-2xl font-bold text-texto mb-6">Configuración</h2>

      <form onSubmit={handleSubmit} className="space-y-6">
        <section className="bg-white rounded-xl shadow-sm border border-gray-100 p-6 space-y-4">
          <h3 className="font-semibold text-texto">Reglas de préstamo</h3>
          <div className="grid grid-cols-2 gap-4">
            <Input
              label="Monto mínimo"
              type="monto"
              min="0.01"
              value={form.montoMinimo}
              id="montoMinimo"
              onChange={cambiar('montoMinimo')}
              error={errores.montoMinimo}
              required
            />
            <Input
              label="Monto máximo"
              type="monto"
              min="0.01"
              value={form.montoMaximo}
              id="montoMaximo"
              onChange={cambiar('montoMaximo')}
              error={errores.montoMaximo}
              required
            />
            <Input
              label="Tasa mínima"
              type="porcentaje"
              step="0.01"
              min="0.01"
              max="999.99"
              value={form.tasaMinima}
              id="tasaMinima"
              onChange={cambiar('tasaMinima')}
              error={errores.tasaMinima}
              required
            />
            <Input
              label="Tasa máxima"
              type="porcentaje"
              step="0.01"
              min="0.01"
              max="999.99"
              value={form.tasaMaxima}
              id="tasaMaxima"
              onChange={cambiar('tasaMaxima')}
              error={errores.tasaMaxima}
              required
            />
            <Input
              label="Plazo mínimo (cuotas)"
              type="number"
              min="1"
              max="3650"
              value={form.plazoMinimo}
              id="plazoMinimo"
              onChange={cambiar('plazoMinimo')}
              error={errores.plazoMinimo}
              required
            />
            <Input
              label="Plazo máximo (cuotas)"
              type="number"
              min="1"
              max="3650"
              value={form.plazoMaximo}
              id="plazoMaximo"
              onChange={cambiar('plazoMaximo')}
              error={errores.plazoMaximo}
              required
            />
            <Input
              label="Días de gracia máximos"
              type="number"
              min="0"
              max="365"
              value={form.diasGraciaMaximo}
              id="diasGraciaMaximo"
              onChange={cambiar('diasGraciaMaximo')}
              error={errores.diasGraciaMaximo}
              required
            />
          </div>
        </section>

        <section className="bg-white rounded-xl shadow-sm border border-gray-100 p-6 space-y-4">
          <h3 className="font-semibold text-texto">Zona horaria</h3>
          <div>
            <Input
              label="Zona (define el «hoy» de vencimientos, mora y recordatorios)"
              list="zonas-sugeridas"
              value={form.zonaHoraria}
              id="zonaHoraria"
              onChange={cambiar('zonaHoraria')}
              error={errores.zonaHoraria}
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
          <h3 className="font-semibold text-texto">Mails</h3>
          <Input
            label="Nombre visible (remitente, asunto y encabezado)"
            value={form.nombreVisible}
            id="nombreVisible"
            onChange={cambiar('nombreVisible')}
            error={errores.nombreVisible}
            maxLength={100}
            required
          />
          <Input
            as="textarea"
            label="Firma de los mails"
            id="firmaMails"
            rows={3}
            value={form.firmaMails}
            onChange={cambiar('firmaMails')}
            error={errores.firmaMails}
            maxLength={100}
            required
          />
        </section>

        {errorGeneral && <Alerta tipo="error">{errorGeneral}</Alerta>}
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
