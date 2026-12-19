import { useState } from 'react';
import Input from '../common/Input';
import Button from '../common/Button';
import { AccionesModal } from '../common/Modal';
import Alerta from '../common/Alerta';
import ClienteForm from './ClienteForm';
import SelectorCliente from './SelectorCliente';
import { createCliente, getTodosLosClientes } from '../../api/clienteApi';
import { formatCurrency, formatFechaLarga } from '../../utils/formatters';
import { FRECUENCIAS, simularPrestamo } from '../../utils/cuotas';
import { useConfiguracion } from '../../hooks/useConfiguracion';
import { useEnvioFormulario } from '../../hooks/useEnvioFormulario';
import { useCarga } from '../../hooks/useCarga';

/** Campo → palabras con que el backend lo nombra en sus errores (reglas del prestamista, cliente inexistente). */
const CLAVES_DEL_SERVIDOR = {
  clienteId: ['cliente'],
  monto: ['monto'],
  tasaInteres: ['tasa', 'interés'],
  plazo: ['plazo', 'cuotas'],
  diasGracia: ['gracia'],
  fechaInicio: ['fecha'],
};

/**
 * Error de un campo que se pasa de las reglas del prestamista (Configuración). Dentro de las reglas no se muestra nada.
 * @param {string} valor - Lo escrito
 * @param {number} minimo - Mínimo de la regla
 * @param {number} maximo - Máximo de la regla
 * @param {Function} [formato] - Cómo mostrar el límite
 * @returns {string|null} Mensaje, o `null` si está dentro
 */
function fueraDeRegla(valor, minimo, maximo, formato = String) {
  if (valor === '' || valor === undefined || minimo === undefined) return null;
  const n = Number(valor);
  if (n < minimo) return `El mínimo es ${formato(minimo)} (se cambia en Configuración)`;
  if (n > maximo) return `El máximo es ${formato(maximo)} (se cambia en Configuración)`;
  return null;
}

/**
 * Formulario de préstamo: cliente con búsqueda (o uno nuevo sin salir), monto, interés total, cuotas, frecuencia y
 * primer cobro; días de gracia en «Más opciones». Abajo, fijo, el resumen de lo que se va a crear. Los límites de
 * Configuración se muestran solo si el valor se pasa: el backend los vuelve a validar.
 * @param {Object} props
 * @param {Function} props.onSubmit - `(datos) => Promise`; si falla, el error queda en el formulario, junto al campo
 * @param {boolean} props.loading - Estado de carga
 * @param {string} [props.clienteInicial] - Cliente ya elegido (al crear desde su ficha)
 */
function PrestamoForm({ onSubmit, loading, clienteInicial = '' }) {
  const [form, setForm] = useState({
    clienteId: clienteInicial,
    monto: '',
    tasaInteres: '',
    plazo: '',
    frecuencia: 'SEMANAL',
    fechaInicio: '',
    diasGracia: '0',
  });
  const [creandoCliente, setCreandoCliente] = useState(false);
  const [guardandoCliente, setGuardandoCliente] = useState(false);
  const { configuracion: reglas } = useConfiguracion();
  const { errores, setErrores, errorGeneral, enviar } = useEnvioFormulario(
    CLAVES_DEL_SERVIDOR,
    'No se pudo crear el préstamo'
  );
  const {
    datos: clientes,
    error: errorClientes,
    recargar: recargarClientes,
  } = useCarga(getTodosLosClientes, 'No se pudieron cargar los clientes');

  const simulacion = simularPrestamo(form);
  const fuera = {
    monto: fueraDeRegla(form.monto, reglas?.montoMinimo, reglas?.montoMaximo, formatCurrency),
    tasaInteres: fueraDeRegla(form.tasaInteres, reglas?.tasaMinima, reglas?.tasaMaxima, (v) => `${v} %`),
    plazo: fueraDeRegla(form.plazo, reglas?.plazoMinimo, reglas?.plazoMaximo, (v) => `${v} cuotas`),
    diasGracia: fueraDeRegla(form.diasGracia, 0, reglas?.diasGraciaMaximo, (v) => `${v} días`),
  };

  const cambiar = (campo, valor) => {
    setForm((actual) => ({ ...actual, [campo]: valor }));
    if (errores[campo]) setErrores({ ...errores, [campo]: null });
  };
  const handleChange = (campo) => (e) => cambiar(campo, e.target.value);

  const handleSubmit = (e) => {
    e.preventDefault();
    const faltan = Object.fromEntries(
      Object.entries({
        clienteId: 'Elegí un cliente',
        monto: 'Completá el monto',
        tasaInteres: 'Completá el interés (puede ser 0)',
        plazo: 'Completá la cantidad de cuotas',
        fechaInicio: 'Elegí la fecha del primer cobro',
      }).filter(([campo]) => form[campo] === '' || form[campo] === undefined)
    );
    if (Object.keys(faltan).length > 0) {
      setErrores({ ...errores, ...faltan });
      return;
    }
    if (Object.values(fuera).some(Boolean)) return;
    setErrores({});
    enviar(() =>
      onSubmit({
        ...form,
        clienteId: parseInt(form.clienteId),
        monto: parseFloat(form.monto),
        tasaInteres: parseFloat(form.tasaInteres),
        plazo: parseInt(form.plazo),
        diasGracia: parseInt(form.diasGracia) || 0,
      })
    );
  };

  // Si falla, el error lo muestra el formulario del cliente, junto al campo.
  const crearCliente = async (datos) => {
    setGuardandoCliente(true);
    try {
      const cliente = (await createCliente(datos)).data.data;
      recargarClientes();
      cambiar('clienteId', String(cliente.id));
      setCreandoCliente(false);
    } finally {
      setGuardandoCliente(false);
    }
  };

  if (creandoCliente) {
    return (
      <div className="space-y-4">
        <p className="text-apoyo text-texto-secundario">
          Registrá al cliente y seguís con el préstamo: lo que ya cargaste no se pierde.
        </p>
        <ClienteForm onSubmit={crearCliente} loading={guardandoCliente} onVolver={() => setCreandoCliente(false)} />
      </div>
    );
  }

  const frecuencia = FRECUENCIAS.find((f) => f.value === form.frecuencia);
  const ejemploMonto = Number(form.monto) || 40000;
  const ejemploTasa = form.tasaInteres === '' ? 20 : Number(form.tasaInteres);

  return (
    <form onSubmit={handleSubmit} className="space-y-4" noValidate>
      {errorGeneral && <Alerta tipo="error">{errorGeneral}</Alerta>}
      <SelectorCliente
        clientes={clientes || []}
        valor={form.clienteId}
        onElegir={(id) => cambiar('clienteId', id)}
        onCrear={() => setCreandoCliente(true)}
        error={errores.clienteId || errorClientes}
      />

      <div className="grid grid-cols-2 gap-4">
        <Input
          label="Monto prestado"
          id="monto"
          error={errores.monto || fuera.monto}
          type="monto"
          value={form.monto}
          onChange={handleChange('monto')}
          placeholder="40.000"
          required
        />
        <Input
          label="Interés total (%)"
          id="tasaInteres"
          error={errores.tasaInteres || fuera.tasaInteres}
          type="porcentaje"
          step="0.1"
          value={form.tasaInteres}
          onChange={handleChange('tasaInteres')}
          placeholder="20"
          required
        />
      </div>
      <p className="-mt-2 text-minimo text-texto-secundario">
        Se aplica una vez sobre el monto: {formatCurrency(ejemploMonto)} al {ejemploTasa} % son{' '}
        {formatCurrency(ejemploMonto * (1 + ejemploTasa / 100))}.
      </p>

      <div className="grid grid-cols-2 gap-4">
        <Input
          label="Cantidad de cuotas"
          id="plazo"
          error={errores.plazo || fuera.plazo}
          type="number"
          inputMode="numeric"
          value={form.plazo}
          onChange={handleChange('plazo')}
          placeholder="4"
          required
        />
        <Input
          as="select"
          label="Frecuencia"
          id="frecuencia"
          value={form.frecuencia}
          onChange={handleChange('frecuencia')}
        >
          {FRECUENCIAS.map((f) => (
            <option key={f.value} value={f.value}>
              {f.label}
            </option>
          ))}
        </Input>
      </div>

      <Input
        label="Primer cobro"
        id="fechaInicio"
        error={errores.fechaInicio}
        type="date"
        value={form.fechaInicio}
        onChange={handleChange('fechaInicio')}
        required
      />

      <details className="group" open={Number(form.diasGracia) > 0 || !!fuera.diasGracia || !!errores.diasGracia}>
        <summary className="cursor-pointer list-none text-apoyo font-medium text-marca min-h-11 flex items-center">
          Más opciones
        </summary>
        <Input
          label="Días de gracia"
          ayuda="Días extra después de cada fecha de cobro antes de que la cuota pase a atrasada."
          id="diasGracia"
          error={errores.diasGracia || fuera.diasGracia}
          type="number"
          inputMode="numeric"
          value={form.diasGracia}
          onChange={handleChange('diasGracia')}
          placeholder="0"
        />
      </details>

      <AccionesModal>
        <div className="flex flex-col gap-3 sm:flex-1 sm:flex-row sm:items-center sm:justify-between">
          <p className="text-apoyo text-texto" aria-live="polite">
            {simulacion ? (
              <>
                {simulacion.cantidad} {simulacion.cantidad === 1 ? 'cuota' : `cuotas ${frecuencia.plural}`} de{' '}
                <strong>{formatCurrency(simulacion.cuota)}</strong>
                {simulacion.ultima !== simulacion.cuota && ` (la última de ${formatCurrency(simulacion.ultima)})`}
                {simulacion.primera &&
                  (simulacion.cantidad === 1
                    ? `, el ${formatFechaLarga(simulacion.primera)}`
                    : `, del ${formatFechaLarga(simulacion.primera)} al ${formatFechaLarga(simulacion.ultimaFecha)}`)}
                . Ganás <strong>{formatCurrency(simulacion.ganancia)}</strong>.
              </>
            ) : (
              <span className="text-texto-secundario">Completá monto, interés y cuotas para ver el resumen.</span>
            )}
          </p>
          <Button type="submit" disabled={loading} className="shrink-0">
            {loading ? 'Creando...' : 'Crear préstamo'}
          </Button>
        </div>
      </AccionesModal>
    </form>
  );
}

export default PrestamoForm;
