import { useCarga } from '../hooks/useCarga';
import Contenido from '../components/common/Contenido';
import Esqueleto from '../components/common/Esqueleto';
import { getPerfil } from '../api/authApi';
import { formatDate } from '../utils/formatters';
import { User } from 'lucide-react';

/**
 * Nombre a mostrar: razón social (empresa), nombre y apellido (persona) o, si no hay datos de cliente, el usuario.
 * @param {Object} perfil - `PerfilResponse` del backend
 * @returns {string}
 */
const nombreVisible = (perfil) =>
  perfil.razonSocial || [perfil.nombre, perfil.apellido].filter(Boolean).join(' ') || perfil.username;

const cargarPerfil = () => getPerfil().then((res) => res.data.data);

/**
 * Página de perfil del usuario.
 * Muestra información completa de la cuenta.
 */
function PerfilPage() {
  const { datos: perfil, cargando, error, recargar } = useCarga(cargarPerfil, 'No se pudo cargar tu perfil');

  if (!perfil) {
    return (
      <div>
        <h2 className="text-2xl font-bold text-texto mb-6">Mi Perfil</h2>
        <Contenido
          cargando={cargando}
          error={error}
          onReintentar={recargar}
          esqueleto={<Esqueleto filas={4} className="max-w-lg space-y-3" />}
        />
      </div>
    );
  }

  return (
    <div>
      <h2 className="text-2xl font-bold text-texto mb-6">Mi Perfil</h2>
      <div className="bg-white rounded-lg shadow p-6 max-w-lg">
        <div className="space-y-4">
          <div className="flex items-center gap-4 mb-6">
            <div className="w-16 h-16 rounded-full bg-primary-100 flex items-center justify-center">
              <User size={32} className="text-marca" aria-hidden="true" />
            </div>
            <div>
              <p className="text-lg font-bold text-texto">{nombreVisible(perfil)}</p>
              {perfil.responsable && <p className="text-sm text-texto-secundario">{perfil.responsable}</p>}
            </div>
          </div>

          <div className="border-t pt-4 space-y-3">
            <div className="flex justify-between">
              <span className="text-sm text-texto-secundario">Usuario</span>
              <span className="text-sm font-medium text-texto">{perfil.username}</span>
            </div>

            {perfil.documento && (
              <div className="flex justify-between">
                <span className="text-sm text-texto-secundario">Documento</span>
                <span className="text-sm font-medium text-texto">{perfil.documento}</span>
              </div>
            )}

            {perfil.email && (
              <div className="flex justify-between">
                <span className="text-sm text-texto-secundario">Email</span>
                <span className="text-sm font-medium text-texto">{perfil.email}</span>
              </div>
            )}

            {perfil.telefono && (
              <div className="flex justify-between">
                <span className="text-sm text-texto-secundario">Teléfono</span>
                <span className="text-sm font-medium text-texto">{perfil.telefono}</span>
              </div>
            )}

            <div className="flex justify-between">
              <span className="text-sm text-texto-secundario">Miembro desde</span>
              <span className="text-sm font-medium text-texto">{formatDate(perfil.createdAt)}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

export default PerfilPage;
