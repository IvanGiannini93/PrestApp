import { useState } from 'react';
import Input from '../common/Input';
import Button from '../common/Button';
import { AccionesModal } from '../common/Modal';
import Alerta from '../common/Alerta';
import { useEnvioFormulario } from '../../hooks/useEnvioFormulario';
import { validateRequired, validateEmail, validatePhone } from '../../utils/validators';

/** Campos que el backend puede rechazar por repetidos (documento o email ya registrados). */
const CLAVES_DEL_SERVIDOR = { documento: ['documento'], email: ['email'], telefono: ['teléfono', 'telefono'] };

/**
 * Formulario de alta o edición de un cliente. El email es opcional: sin él no le llegan mails y entra al portal con
 * su documento, por el enlace de invitación. Los errores del servidor (ej. documento repetido) se muestran junto al
 * campo.
 * @param {Object} props
 * @param {Function} props.onSubmit - `(datos) => Promise`; si falla, el error queda en el formulario
 * @param {boolean} props.loading - Estado de carga
 * @param {Function} [props.onVolver] - Muestra «Volver» (cuando el alta es un paso de otro formulario)
 * @param {Object} [props.inicial] - Cliente a editar (sin él, es un alta)
 */
function ClienteForm({ onSubmit, loading, onVolver, inicial }) {
  const editando = !!inicial;
  const [form, setForm] = useState({
    nombre: inicial?.nombre || '',
    apellido: inicial?.apellido || '',
    documento: inicial?.documento || '',
    telefono: inicial?.telefono || '',
    email: inicial?.email || '',
    razonSocial: inicial?.razonSocial || '',
  });
  const {
    errores: errors,
    setErrores: setErrors,
    errorGeneral,
    enviar,
  } = useEnvioFormulario(
    CLAVES_DEL_SERVIDOR,
    editando ? 'No se pudieron guardar los cambios' : 'No se pudo registrar el cliente'
  );

  const validate = () => {
    const newErrors = {};
    newErrors.nombre = validateRequired(form.nombre, 'Nombre');
    newErrors.apellido = validateRequired(form.apellido, 'Apellido');
    newErrors.documento = validateRequired(form.documento, 'Documento');
    newErrors.telefono = validatePhone(form.telefono);
    newErrors.email = form.email.trim() ? validateEmail(form.email.trim()) : null;

    const filtered = Object.fromEntries(Object.entries(newErrors).filter(([, v]) => v !== null));
    setErrors(filtered);
    return Object.keys(filtered).length === 0;
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    if (validate()) {
      enviar(() => onSubmit({ ...form, email: form.email.trim() || null }));
    }
  };

  const handleChange = (field) => (e) => {
    setForm({ ...form, [field]: e.target.value });
    if (errors[field]) setErrors({ ...errors, [field]: null });
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-5">
      {errorGeneral && <Alerta tipo="error">{errorGeneral}</Alerta>}
      {/* Datos personales */}
      <div>
        <p className="text-sm font-medium text-texto-secundario mb-3">Datos personales</p>
        <div className="grid grid-cols-2 gap-4">
          <Input
            label="Nombre *"
            id="nombre"
            value={form.nombre}
            onChange={handleChange('nombre')}
            error={errors.nombre}
            placeholder="Juan"
          />
          <Input
            label="Apellido *"
            id="apellido"
            value={form.apellido}
            onChange={handleChange('apellido')}
            error={errors.apellido}
            placeholder="Pérez"
          />
        </div>
        <div className="mt-3">
          <Input
            label="Documento (DNI/CUIT) *"
            id="documento"
            value={form.documento}
            onChange={handleChange('documento')}
            error={errors.documento}
            placeholder="12345678"
          />
        </div>
        <div className="grid grid-cols-2 gap-4 mt-3">
          <Input
            label="Teléfono *"
            id="telefono"
            value={form.telefono}
            onChange={handleChange('telefono')}
            error={errors.telefono}
            placeholder="1112345678"
          />
          <Input
            label="Email"
            id="email"
            type="email"
            value={form.email}
            onChange={handleChange('email')}
            error={errors.email}
            placeholder="juan@email.com"
          />
        </div>
        <p className="text-apoyo text-texto-secundario mt-2">
          {editando
            ? 'El cliente entra al portal con su email (o, si no tiene, con su documento). Si lo cambiás, la próxima vez entra con el nuevo.'
            : 'El email es opcional. Con email le mandamos el acceso y los recordatorios; sin email, entra con su documento por el enlace de invitación de su ficha.'}
        </p>
      </div>

      {/* Datos del comercio */}
      <div className="border-t pt-4">
        <p className="text-sm font-medium text-texto-secundario mb-3">
          Datos del comercio <span className="text-texto-secundario font-normal">(opcional)</span>
        </p>
        <Input
          label="Nombre del comercio"
          id="razonSocial"
          value={form.razonSocial}
          onChange={handleChange('razonSocial')}
          placeholder="Mi Negocio S.R.L."
        />
      </div>

      <AccionesModal>
        {onVolver && (
          <Button variant="secundario" onClick={onVolver} disabled={loading}>
            Volver
          </Button>
        )}
        <Button type="submit" cargando={loading}>
          {editando ? 'Guardar cambios' : 'Registrar cliente'}
        </Button>
      </AccionesModal>
    </form>
  );
}

export default ClienteForm;
