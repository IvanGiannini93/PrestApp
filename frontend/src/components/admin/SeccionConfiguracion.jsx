import { useState } from 'react';
import Alerta from '../common/Alerta';
import Button from '../common/Button';
import { useEnvioFormulario } from '../../hooks/useEnvioFormulario';

/**
 * Una sección de Configuración con su propio Guardar: edita solo sus campos y, al guardar, manda la configuración
 * guardada con esos campos cambiados (lo que se esté editando en otra sección no se guarda). Los errores del servidor
 * van junto a su campo, con foco; los que no son de un campo, junto al botón de esta sección.
 * @param {Object} props
 * @param {string} props.titulo - Título de la sección
 * @param {string} [props.descripcion] - Para qué sirve
 * @param {Object} props.configuracion - Configuración guardada
 * @param {Object<string, string[]>} props.claves - Campo de la sección → palabras con que lo nombra el backend
 *   (constante de módulo)
 * @param {string[]} [props.numericos] - Campos que se mandan como número
 * @param {Function} props.guardar - `(configuracion) => Promise<Object>`: guarda y devuelve la guardada
 * @param {Function} props.children - `({ form, cambiar, errores }) => ReactNode`: los campos
 */
function SeccionConfiguracion({ titulo, descripcion, configuracion, claves, numericos = [], guardar, children }) {
  const campos = Object.keys(claves);
  const valoresGuardados = () => Object.fromEntries(campos.map((c) => [c, configuracion[c] ?? '']));
  const [form, setForm] = useState(valoresGuardados);
  const [guardando, setGuardando] = useState(false);
  const { errores, setErrores, errorGeneral, enviar } = useEnvioFormulario(claves, `No se pudo guardar «${titulo}»`);
  const cambiado = campos.some((c) => String(form[c]) !== String(configuracion[c] ?? ''));

  const cambiar = (campo) => (e) => {
    setForm({ ...form, [campo]: e.target.value });
    if (errores[campo]) setErrores({ ...errores, [campo]: null });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setGuardando(true);
    setErrores({});
    const datos = { ...configuracion, ...form };
    numericos.forEach((campo) => {
      datos[campo] = Number(datos[campo]);
    });
    await enviar(() => guardar(datos, titulo));
    setGuardando(false);
  };

  return (
    <form
      onSubmit={handleSubmit}
      className="bg-superficie border border-borde rounded-tarjeta p-5 space-y-4"
      noValidate
    >
      <div>
        <h2 className="text-seccion text-texto">{titulo}</h2>
        {descripcion && <p className="text-apoyo text-texto-secundario">{descripcion}</p>}
      </div>
      {children({ form, cambiar, errores })}
      {errorGeneral && <Alerta tipo="error">{errorGeneral}</Alerta>}
      <div className="flex justify-end">
        <Button type="submit" cargando={guardando} disabled={!cambiado && !guardando}>
          Guardar
        </Button>
      </div>
    </form>
  );
}

export default SeccionConfiguracion;
