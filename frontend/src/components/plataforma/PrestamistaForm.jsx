import { useState } from 'react';
import Input from '../common/Input';
import Button from '../common/Button';

/**
 * Sugiere un slug a partir del nombre: minúsculas, sin acentos, con guiones.
 * @param {string} nombre - Nombre del negocio
 * @returns {string} Slug sugerido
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
 * Dirección que va a tener el prestamista. En `admin.<dominio>` es `https://<slug>.<dominio>`; en desarrollo
 * (sin subdominio) es el login con `?prestamista=<slug>`.
 * @param {string} slug - Slug del prestamista
 * @returns {string} URL de vista previa
 */
function urlDelPrestamista(slug) {
  const { hostname, origin } = window.location;
  const valor = slug || '<slug>';
  if (hostname.startsWith('admin.')) {
    return `https://${valor}.${hostname.slice('admin.'.length)}`;
  }
  return `${origin}/login?prestamista=${valor}`;
}

/**
 * Formulario de alta de un prestamista: nombre del negocio, slug (con vista previa de la URL) y su responsable.
 * @param {Object} props
 * @param {Function} props.onSubmit - Recibe `{ nombre, slug, nombreResponsable, emailAdmin }`
 * @param {Function} props.onCancel - Cancela el alta
 * @param {boolean} props.enviando - Si el alta está en curso
 * @param {string} props.error - Error del backend para mostrar
 */
function PrestamistaForm({ onSubmit, onCancel, enviando, error }) {
  const [nombre, setNombre] = useState('');
  const [slug, setSlug] = useState('');
  const [slugEditado, setSlugEditado] = useState(false);
  const [nombreResponsable, setNombreResponsable] = useState('');
  const [emailAdmin, setEmailAdmin] = useState('');

  const cambiarNombre = (valor) => {
    setNombre(valor);
    if (!slugEditado) {
      setSlug(sugerirSlug(valor));
    }
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    onSubmit({ nombre: nombre.trim(), slug: slug.trim(), nombreResponsable: nombreResponsable.trim(), emailAdmin });
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      {error && (
        <div className="bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-lg text-sm">{error}</div>
      )}
      <Input
        label="Nombre del negocio"
        value={nombre}
        onChange={(e) => cambiarNombre(e.target.value)}
        maxLength={100}
        required
      />
      <div>
        <Input
          label="Slug (subdominio)"
          value={slug}
          onChange={(e) => {
            setSlugEditado(true);
            setSlug(e.target.value.toLowerCase());
          }}
          pattern="[a-z0-9](?:[a-z0-9\-]*[a-z0-9])?"
          title="Minúsculas, números y guiones; sin guion al principio ni al final"
          minLength={3}
          maxLength={50}
          required
        />
        <p className="mt-1 text-xs text-gray-500">
          Va a entrar por <span className="font-mono text-gray-700">{urlDelPrestamista(slug)}</span>
        </p>
      </div>
      <Input
        label="Nombre del responsable"
        value={nombreResponsable}
        onChange={(e) => setNombreResponsable(e.target.value)}
        maxLength={100}
      />
      <Input
        label="Email del responsable (usuario admin)"
        type="email"
        value={emailAdmin}
        onChange={(e) => setEmailAdmin(e.target.value)}
        maxLength={50}
        required
      />
      <p className="text-xs text-gray-500">Le vamos a enviar una contraseña temporal a ese email.</p>
      <div className="flex gap-3 justify-end pt-2">
        <Button type="button" variant="secondary" onClick={onCancel}>
          Cancelar
        </Button>
        <Button type="submit" disabled={enviando}>
          {enviando ? 'Creando...' : 'Crear prestamista'}
        </Button>
      </div>
    </form>
  );
}

export default PrestamistaForm;
