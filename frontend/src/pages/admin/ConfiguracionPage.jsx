import { useEffect } from 'react';
import Input from '../../components/common/Input';
import Contenido from '../../components/common/Contenido';
import Esqueleto from '../../components/common/Esqueleto';
import SeccionConfiguracion from '../../components/admin/SeccionConfiguracion';
import SelectorDeColor from '../../components/admin/SelectorDeColor';
import LogoDelNegocio from '../../components/admin/LogoDelNegocio';
import { useMarca } from '../../hooks/useMarca';
import { useConfiguracion } from '../../hooks/useConfiguracion';
import { useAuth } from '../../hooks/useAuth';
import { useAvisos } from '../../hooks/useAvisos';
import { marcarConfiguracionRevisada } from '../../utils/primerosPasos';

/** Zonas horarias de la lista, con un nombre que se entiende. Si la guardada no está, se agrega tal cual. */
const ZONAS = {
  'America/Argentina/Buenos_Aires': 'Argentina',
  'America/Montevideo': 'Uruguay',
  'America/Santiago': 'Chile',
  'America/Asuncion': 'Paraguay',
  'America/La_Paz': 'Bolivia',
  'America/Lima': 'Perú',
  'America/Bogota': 'Colombia',
  'America/Mexico_City': 'México (Ciudad de México)',
  'Europe/Madrid': 'España (Madrid)',
};

/*
 * Campo → palabras con que el backend lo nombra en sus errores, por sección (constantes de módulo: el hook de envío las
 * usa como dependencia).
 */
const CLAVES_NEGOCIO = { nombreVisible: ['nombre visible'], zonaHoraria: ['zona'] };
const CLAVES_REGLAS = {
  montoMinimo: ['monto mínimo'],
  montoMaximo: ['monto máximo'],
  tasaMinima: ['tasa mínima'],
  tasaMaxima: ['tasa máxima'],
  plazoMinimo: ['plazo mínimo'],
  plazoMaximo: ['plazo máximo'],
  diasGraciaMaximo: ['gracia'],
};
const CLAVES_MAILS = { firmaMails: ['firma'] };
const CLAVES_COBROS = { aliasPago: ['alias'], telefonoContacto: ['teléfono'] };
const CLAVES_COLOR = { colorMarca: ['color'] };

/**
 * Configuración del prestamista (admin), cada sección con su Guardar: «Mi negocio» (nombre y zona horaria), «Color»,
 * «Reglas de préstamo» (rigen desde el próximo préstamo), «Cobros y contacto» (alias y teléfono que ven los clientes) y
 * «Mails» (firma, con vista previa). El logo se guarda al
 * elegirlo. Nombre, color y logo repintan la app enseguida.
 */
function ConfiguracionPage() {
  const { configuracion, error, recargar, guardar } = useConfiguracion();
  const { user, login, token } = useAuth();
  const { avisar } = useAvisos();
  const { marca, actualizarMarca } = useMarca();

  // Primer paso de la bienvenida: abrir esta pantalla ya cuenta como revisar montos y tasas.
  useEffect(() => {
    marcarConfiguracionRevisada(user?.prestamista);
  }, [user?.prestamista]);

  const guardarSeccion = async (datos, titulo) => {
    const guardada = await guardar(datos);
    // El nombre visible se muestra en el encabezado: actualizarlo en la sesión.
    if (user && guardada.nombreVisible !== user.prestamista) {
      login(token, { ...user, prestamista: guardada.nombreVisible });
    }
    actualizarMarca({ ...marca, nombre: guardada.nombreVisible, color: guardada.colorMarca });
    avisar(
      titulo === 'Reglas de préstamo'
        ? 'Guardaste las reglas. Rigen desde el próximo préstamo.'
        : `Guardaste «${titulo}».`
    );
    return guardada;
  };

  return (
    <div className="max-w-3xl space-y-6">
      <h1 className="text-titulo text-texto">Configuración</h1>
      {!configuracion ? (
        <Contenido
          cargando={!error}
          error={error}
          onReintentar={recargar}
          esqueleto={<Esqueleto filas={3} alto="h-40" />}
        />
      ) : (
        // Cada sección guarda solo lo suyo sobre la configuración guardada; lo que se edita en otra queda como está.
        <div className="space-y-6">
          <SeccionConfiguracion
            titulo="Mi negocio"
            configuracion={configuracion}
            claves={CLAVES_NEGOCIO}
            guardar={guardarSeccion}
          >
            {({ form, cambiar, errores }) => (
              <>
                <Input
                  label="Nombre del negocio"
                  ayuda="Lo ven tus clientes: en el portal, como remitente y en el asunto de los mails."
                  id="nombreVisible"
                  value={form.nombreVisible}
                  onChange={cambiar('nombreVisible')}
                  error={errores.nombreVisible}
                  maxLength={100}
                  required
                />
                <Input
                  as="select"
                  label="País o zona horaria"
                  ayuda="Define qué día es «hoy» para los vencimientos, la mora y los recordatorios."
                  id="zonaHoraria"
                  value={form.zonaHoraria}
                  onChange={cambiar('zonaHoraria')}
                  error={errores.zonaHoraria}
                  required
                >
                  {!ZONAS[configuracion.zonaHoraria] && configuracion.zonaHoraria && (
                    <option value={configuracion.zonaHoraria}>{configuracion.zonaHoraria}</option>
                  )}
                  {Object.entries(ZONAS).map(([zona, nombre]) => (
                    <option key={zona} value={zona}>
                      {nombre}
                    </option>
                  ))}
                </Input>
              </>
            )}
          </SeccionConfiguracion>

          <SeccionConfiguracion
            titulo="Color"
            configuracion={configuracion}
            claves={CLAVES_COLOR}
            guardar={guardarSeccion}
          >
            {({ form, cambiar }) => <SelectorDeColor valor={form.colorMarca} onChange={cambiar('colorMarca')} />}
          </SeccionConfiguracion>

          <LogoDelNegocio />

          <SeccionConfiguracion
            titulo="Reglas de préstamo"
            descripcion="Límites al dar un préstamo. Los cambios rigen desde el próximo; los que ya diste no cambian."
            configuracion={configuracion}
            claves={CLAVES_REGLAS}
            numericos={Object.keys(CLAVES_REGLAS)}
            guardar={guardarSeccion}
          >
            {({ form, cambiar, errores }) => {
              const campo = (id, label, props) => (
                <Input
                  label={label}
                  id={id}
                  value={form[id]}
                  onChange={cambiar(id)}
                  error={errores[id]}
                  required
                  {...props}
                />
              );
              return (
                <div className="grid gap-4 sm:grid-cols-2">
                  {campo('montoMinimo', 'Monto mínimo', { type: 'monto' })}
                  {campo('montoMaximo', 'Monto máximo', { type: 'monto' })}
                  {campo('tasaMinima', 'Interés total mínimo', { type: 'porcentaje', step: '0.01', max: '999.99' })}
                  {campo('tasaMaxima', 'Interés total máximo', { type: 'porcentaje', step: '0.01', max: '999.99' })}
                  {campo('plazoMinimo', 'Mínimo de cuotas', { type: 'number', min: '1', max: '3650' })}
                  {campo('plazoMaximo', 'Máximo de cuotas', { type: 'number', min: '1', max: '3650' })}
                  {campo('diasGraciaMaximo', 'Días de gracia máximos', {
                    type: 'number',
                    min: '0',
                    max: '365',
                    ayuda: 'Cuántos días se puede correr el primer cobro.',
                  })}
                </div>
              );
            }}
          </SeccionConfiguracion>

          <SeccionConfiguracion
            titulo="Cobros y contacto"
            descripcion="Tus clientes lo ven en su portal, en «Cómo pagar»."
            configuracion={configuracion}
            claves={CLAVES_COBROS}
            guardar={guardarSeccion}
          >
            {({ form, cambiar, errores }) => (
              <>
                <Input
                  label="Alias o CBU para transferir"
                  id="aliasPago"
                  value={form.aliasPago}
                  onChange={cambiar('aliasPago')}
                  error={errores.aliasPago}
                  maxLength={100}
                  placeholder="mi.alias.mp"
                />
                <Input
                  label="Teléfono (WhatsApp)"
                  id="telefonoContacto"
                  type="tel"
                  value={form.telefonoContacto}
                  onChange={cambiar('telefonoContacto')}
                  error={errores.telefonoContacto}
                  maxLength={30}
                  placeholder="11 5555-1234"
                  ayuda="Para que tus clientes te escriban o te llamen."
                />
              </>
            )}
          </SeccionConfiguracion>

          <SeccionConfiguracion
            titulo="Mails"
            descripcion="Los recordatorios y avisos que reciben tus clientes."
            configuracion={configuracion}
            claves={CLAVES_MAILS}
            guardar={guardarSeccion}
          >
            {({ form, cambiar, errores }) => (
              <>
                <Input
                  as="textarea"
                  label="Firma"
                  id="firmaMails"
                  rows={3}
                  value={form.firmaMails}
                  onChange={cambiar('firmaMails')}
                  error={errores.firmaMails}
                  maxLength={100}
                  required
                />
                <figure>
                  <figcaption className="text-apoyo font-medium text-texto-secundario mb-1">
                    Así termina un mail (ejemplo)
                  </figcaption>
                  <div className="rounded-campo border border-borde bg-fondo-suave p-4 text-apoyo text-texto">
                    <p className="text-texto-secundario">
                      De: {configuracion.nombreVisible} · Asunto: {configuracion.nombreVisible} - Recordatorio de cuota
                    </p>
                    <p className="mt-3">Hola Ana, mañana vence tu cuota 2 de $ 10.000,00.</p>
                    <p className="mt-3 whitespace-pre-line">
                      Saludos,
                      {'\n'}
                      {form.firmaMails || '…'}
                    </p>
                  </div>
                </figure>
              </>
            )}
          </SeccionConfiguracion>
        </div>
      )}
    </div>
  );
}

export default ConfiguracionPage;
