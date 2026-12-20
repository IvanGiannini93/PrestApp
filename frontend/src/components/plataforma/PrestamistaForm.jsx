import { useState } from 'react';
import Input from '../common/Input';
import Button from '../common/Button';
import { AccionesModal } from '../common/Modal';
import Alerta from '../common/Alerta';

/**
 * Sugiere la dirección web a partir del nombre: minúsculas, sin acentos, con guiones.
 * @param {string} nombre - Nombre del negocio
 * @returns {string} Dirección sugerida (el slug)
 */
function sugerirSlug(nombre) {
  return nombre
    .normalize('NFD')
    .replace(/[̀-ͯ]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, 50);
}

/**
 * Dirección por la que va a entrar el prestamista. En `admin.<dominio>` es `<protocolo>//<slug>.<dominio>` (con el
 * puerto, si hay); en desarrollo
 * (sin subdominio) es el login con `?prestamista=<slug>`.
 * @param {string} slug - Dirección elegida
 * @returns {string} URL completa
 */
function urlDelPrestamista(slug) {
  const { host, origin, protocol } = window.location;
  const valor = slug || '…';
  if (host.startsWith('admin.')) {
    return `${protocol}//${valor}.${host.slice('admin.'.length)}`;
  }
  return `${origin}/login?prestamista=${valor}`;
}

/** Formato válido de la dirección: el mismo que valida el backend. */
const FORMATO_SLUG = /^[a-z0-9](?:[a-z0-9-]*[a-z0-9])?$/;

/**
 * Alta de un prestamista en dos pasos: los datos (nombre, dirección web con vista previa, responsable y email) y una
 * confirmación con el email bien grande, porque ahí llega el acceso y después no se puede corregir.
 * @param {Object} props
 * @param {Function} props.onSubmit - Recibe `{ nombre, slug, nombreResponsable, emailAdmin }`
 * @param {Function} props.onCancel - Cancela el alta
 * @param {boolean} props.enviando - Si el alta está en curso
 * @param {string} props.error - Error del backend para mostrar
 */
function PrestamistaForm({ onSubmit, onCancel, enviando, error }) {
  const [datos, setDatos] = useState({ nombre: '', slug: '', nombreResponsable: '', emailAdmin: '' });
  const [slugEditado, setSlugEditado] = useState(false);
  const [errores, setErrores] = useState({});
  const [revisando, setRevisando] = useState(false);

  const cambiar = (campo, valor) => {
    const nuevos = { ...datos, [campo]: valor };
    if (campo === 'nombre' && !slugEditado) nuevos.slug = sugerirSlug(valor);
    setDatos(nuevos);
    if (errores[campo]) setErrores({ ...errores, [campo]: null });
  };

  const revisar = (e) => {
    e.preventDefault();
    const nuevos = {};
    if (!datos.nombre.trim()) nuevos.nombre = 'Escribí el nombre del negocio';
    if (datos.slug.length < 3 || !FORMATO_SLUG.test(datos.slug)) {
      nuevos.slug = 'Al menos 3 caracteres: minúsculas, números y guiones (no al principio ni al final)';
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(datos.emailAdmin.trim())) nuevos.emailAdmin = 'Escribí un email válido';
    setErrores(nuevos);
    const primero = Object.keys(nuevos)[0];
    if (primero) {
      document.getElementById(`alta-${primero}`)?.focus();
      return;
    }
    setRevisando(true);
  };

  const crear = () =>
    onSubmit({
      nombre: datos.nombre.trim(),
      slug: datos.slug.trim(),
      nombreResponsable: datos.nombreResponsable.trim(),
      emailAdmin: datos.emailAdmin.trim(),
    });

  if (revisando) {
    return (
      <div className="space-y-4">
        {error && <Alerta tipo="error">{error}</Alerta>}
        <p className="text-cuerpo text-texto">Le vamos a mandar el usuario y una contraseña temporal a:</p>
        <p className="break-all rounded-campo bg-fondo-suave p-4 text-seccion text-texto">{datos.emailAdmin.trim()}</p>
        <p className="text-apoyo text-texto-secundario">
          Revisá que esté bien escrito: después no se puede cambiar desde acá.
        </p>
        <dl className="space-y-1 text-apoyo">
          <div className="flex gap-2">
            <dt className="text-texto-secundario">Negocio:</dt>
            <dd className="text-texto">{datos.nombre.trim()}</dd>
          </div>
          <div className="flex gap-2">
            <dt className="text-texto-secundario">Entra por:</dt>
            <dd className="break-all text-texto">{urlDelPrestamista(datos.slug)}</dd>
          </div>
        </dl>
        <AccionesModal>
          <Button variant="secundario" onClick={() => setRevisando(false)} disabled={enviando}>
            Corregir
          </Button>
          <Button onClick={crear} cargando={enviando}>
            Crear y mandar acceso
          </Button>
        </AccionesModal>
      </div>
    );
  }

  return (
    <form onSubmit={revisar} className="space-y-4" noValidate>
      {error && <Alerta tipo="error">{error}</Alerta>}
      <Input
        label="Nombre del negocio"
        id="alta-nombre"
        value={datos.nombre}
        onChange={(e) => cambiar('nombre', e.target.value)}
        error={errores.nombre}
        maxLength={100}
        required
      />
      <Input
        label="Dirección web"
        id="alta-slug"
        value={datos.slug}
        onChange={(e) => {
          setSlugEditado(true);
          cambiar('slug', e.target.value.toLowerCase());
        }}
        error={errores.slug}
        ayuda={`Va a entrar por ${urlDelPrestamista(datos.slug)}. No se puede cambiar después.`}
        autoCapitalize="none"
        maxLength={50}
        required
      />
      <Input
        label="Nombre del responsable"
        id="alta-nombreResponsable"
        value={datos.nombreResponsable}
        onChange={(e) => cambiar('nombreResponsable', e.target.value)}
        maxLength={100}
      />
      <Input
        label="Email del responsable"
        id="alta-emailAdmin"
        type="email"
        value={datos.emailAdmin}
        onChange={(e) => cambiar('emailAdmin', e.target.value)}
        error={errores.emailAdmin}
        ayuda="Es su usuario: ahí le llega la contraseña temporal."
        autoComplete="off"
        maxLength={50}
        required
      />
      <AccionesModal>
        <Button type="button" variant="secundario" onClick={onCancel}>
          Cancelar
        </Button>
        <Button type="submit">Revisar y crear</Button>
      </AccionesModal>
    </form>
  );
}

export default PrestamistaForm;
