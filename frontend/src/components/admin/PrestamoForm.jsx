import { useState, useEffect } from 'react';
import Input from '../common/Input';
import Button from '../common/Button';
import { AccionesModal } from '../common/Modal';
import { getClientes } from '../../api/clienteApi';
import { formatCurrency } from '../../utils/formatters';
import { useConfiguracion } from '../../hooks/useConfiguracion';
import { useEnvioFormulario } from '../../hooks/useEnvioFormulario';
import { useCarga } from '../../hooks/useCarga';
import Alerta from '../common/Alerta';

/** Campo → palabras con que el backend lo nombra en sus errores (reglas del prestamista, cliente inexistente). */
const cargarClientes = () =>
  getClientes(0, 1000).then((res) => {
    const data = res.data.data;
    return data.content || data || [];
  });

const CLAVES_DEL_SERVIDOR = {
  clienteId: ['cliente'],
  monto: ['monto'],
  tasaInteres: ['tasa', 'interés'],
  plazo: ['plazo', 'cuotas'],
  diasGracia: ['gracia'],
  fechaInicio: ['fecha'],
};

/**
 * Formulario de creación de préstamos con cálculo en vivo.
 * Los límites (monto, tasa, plazo, días de gracia) son los de la configuración del prestamista: el backend los
 * vuelve a validar, pero así el formulario avisa antes de enviar.
 * @param {Object} props
 * @param {Function} props.onSubmit - `(datos) => Promise`; si falla, el error queda en el formulario, junto al campo
 * @param {boolean} props.loading - Estado de carga
 */
function PrestamoForm({ onSubmit, loading }) {
  const [form, setForm] = useState({
    clienteId: '',
    monto: '',
    tasaInteres: '',
    plazo: '',
    frecuencia: 'SEMANAL',
    fechaInicio: '',
    diasGracia: '0',
  });
  const [preview, setPreview] = useState(null);
  const { configuracion: reglas } = useConfiguracion();
  const { errores, setErrores, errorGeneral, enviar } = useEnvioFormulario(
    CLAVES_DEL_SERVIDOR,
    'No se pudo crear el préstamo'
  );

  const { datos: clientesCargados, error: errorClientes } = useCarga(
    cargarClientes,
    'No se pudieron cargar los clientes'
  );
  const clientes = clientesCargados || [];

  useEffect(() => {
    const { monto, tasaInteres, plazo } = form;
    if (monto && tasaInteres && plazo) {
      const total = parseFloat(monto) * (1 + parseFloat(tasaInteres) / 100);
      const numCuotas = parseInt(plazo);
      if (numCuotas > 0) {
        setPreview({ total, numCuotas, montoCuota: total / numCuotas });
      } else {
        setPreview(null);
      }
    } else {
      setPreview(null);
    }
  }, [form]);

  const handleSubmit = (e) => {
    e.preventDefault();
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

  const handleChange = (field) => (e) => {
    setForm({ ...form, [field]: e.target.value });
    if (errores[field]) setErrores({ ...errores, [field]: null });
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      {errorGeneral && <Alerta tipo="error">{errorGeneral}</Alerta>}
      <Input
        as="select"
        label="Cliente"
        id="clienteId"
        error={errores.clienteId || errorClientes}
        value={form.clienteId}
        onChange={handleChange('clienteId')}
        required
      >
        <option value="">Seleccionar cliente...</option>
        {clientes.map((c) => (
          <option key={c.id} value={c.id}>
            {c.nombreCompleto || c.razonSocial}
            {c.razonSocial && c.nombreCompleto ? ` - ${c.razonSocial}` : ''}
          </option>
        ))}
      </Input>
      {reglas && (
        <p className="text-xs text-texto-secundario">
          Tus reglas: monto de {formatCurrency(reglas.montoMinimo)} a {formatCurrency(reglas.montoMaximo)}, tasa de{' '}
          {reglas.tasaMinima}% a {reglas.tasaMaxima}%, de {reglas.plazoMinimo} a {reglas.plazoMaximo} cuotas y hasta{' '}
          {reglas.diasGraciaMaximo} días de gracia (se cambian en Configuración).
        </p>
      )}
      <div className="grid grid-cols-2 gap-4">
        <Input
          label="Monto"
          id="monto"
          error={errores.monto}
          type="monto"
          value={form.monto}
          onChange={handleChange('monto')}
          placeholder="10.000"
          min={reglas?.montoMinimo}
          max={reglas?.montoMaximo}
          required
        />
        <Input
          label="Tasa de Interés"
          id="tasaInteres"
          error={errores.tasaInteres}
          type="porcentaje"
          step="0.1"
          value={form.tasaInteres}
          onChange={handleChange('tasaInteres')}
          placeholder="10"
          min={reglas?.tasaMinima}
          max={reglas?.tasaMaxima}
          required
        />
      </div>
      <div className="grid grid-cols-2 gap-4">
        <Input
          label="Plazo (cuotas)"
          id="plazo"
          error={errores.plazo}
          type="number"
          value={form.plazo}
          onChange={handleChange('plazo')}
          placeholder="10"
          min={reglas?.plazoMinimo}
          max={reglas?.plazoMaximo}
          required
        />
        <Input
          as="select"
          label="Frecuencia"
          id="frecuencia"
          value={form.frecuencia}
          onChange={handleChange('frecuencia')}
        >
          <option value="DIARIA">Diaria</option>
          <option value="SEMANAL">Semanal</option>
          <option value="QUINCENAL">Quincenal</option>
          <option value="MENSUAL">Mensual</option>
        </Input>
      </div>
      <div className="grid grid-cols-2 gap-4">
        <Input
          label="Fecha primer cobro"
          id="fechaInicio"
          error={errores.fechaInicio}
          type="date"
          value={form.fechaInicio}
          onChange={handleChange('fechaInicio')}
          required
        />
        <Input
          label="Días de gracia"
          id="diasGracia"
          error={errores.diasGracia}
          type="number"
          value={form.diasGracia}
          onChange={handleChange('diasGracia')}
          placeholder="0"
          min="0"
          max={reglas?.diasGraciaMaximo}
        />
      </div>

      {preview && (
        <div className="p-4 bg-blue-50 rounded-md">
          <p className="text-sm font-medium text-blue-800">Vista previa:</p>
          <p className="text-sm text-blue-700">Total a pagar: {formatCurrency(preview.total)}</p>
          <p className="text-sm text-blue-700">
            Cuotas: {preview.numCuotas} de {formatCurrency(preview.montoCuota)}
          </p>
          {parseInt(form.diasGracia) > 0 && (
            <p className="text-sm text-blue-700">Gracia: {form.diasGracia} días después de cada cobro</p>
          )}
        </div>
      )}

      <AccionesModal>
        <Button type="submit" disabled={loading}>
          {loading ? 'Creando...' : 'Crear Préstamo'}
        </Button>
      </AccionesModal>
    </form>
  );
}

export default PrestamoForm;
