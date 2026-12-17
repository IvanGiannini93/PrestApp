import { useEffect, useState } from 'react';
import Table from '../../components/common/Table';
import Modal from '../../components/common/Modal';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import StatusBadge from '../../components/common/StatusBadge';
import PrestamistaForm from '../../components/plataforma/PrestamistaForm';
import { usePrestamistas } from '../../hooks/usePrestamistas';
import { formatDate } from '../../utils/formatters';

const COLUMNAS = [
  { key: 'nombre', label: 'Prestamista' },
  { key: 'estado', label: 'Estado' },
  { key: 'clientes', label: 'Clientes' },
  { key: 'prestamosActivos', label: 'Préstamos activos' },
  { key: 'ultimoAcceso', label: 'Último acceso' },
  { key: 'acciones', label: '' },
];

/** Textos de cada acción que pide confirmación. */
const CONFIRMACIONES = {
  suspender: {
    titulo: 'Suspender prestamista',
    texto: (p) =>
      `¿Suspender a ${p.nombre}? Ninguno de sus usuarios (admin ni clientes) va a poder entrar y sus sesiones abiertas se cierran.`,
    boton: 'Suspender',
    variante: 'danger',
    exito: (p) => `${p.nombre} quedó suspendido`,
  },
  reactivar: {
    titulo: 'Reactivar prestamista',
    texto: (p) => `¿Reactivar a ${p.nombre}? Sus usuarios vuelven a poder entrar.`,
    boton: 'Reactivar',
    variante: 'primary',
    exito: (p) => `${p.nombre} está activo de nuevo`,
  },
  reenviar: {
    titulo: 'Reenviar acceso',
    texto: (p) =>
      `¿Enviarle al admin de ${p.nombre} una contraseña temporal nueva? La actual deja de funcionar y sus sesiones se cierran.`,
    boton: 'Reenviar',
    variante: 'primary',
    exito: (p) => `Le enviamos el acceso al admin de ${p.nombre}`,
  },
};

/**
 * Panel de la plataforma (SUPERADMIN): prestamistas con sus métricas, alta, edición, suspensión, reactivación y
 * reenvío del acceso a su admin. Nunca muestra datos de los clientes.
 */
function PrestamistasPage() {
  const { prestamistas, loading, error, fetchPrestamistas, crear, editar, suspender, reactivar, reenviarAcceso } =
    usePrestamistas();
  const [exito, setExito] = useState('');
  const [alta, setAlta] = useState({ abierta: false, enviando: false, error: '' });
  const [edicion, setEdicion] = useState(null);
  const [confirmacion, setConfirmacion] = useState(null);

  useEffect(() => {
    fetchPrestamistas();
  }, [fetchPrestamistas]);

  const avisar = (mensaje) => {
    setExito(mensaje);
    setTimeout(() => setExito(''), 4000);
  };

  const handleAlta = async (data) => {
    setAlta({ abierta: true, enviando: true, error: '' });
    try {
      await crear(data);
      setAlta({ abierta: false, enviando: false, error: '' });
      avisar(`${data.nombre} quedó creado. Le enviamos la contraseña temporal a ${data.emailAdmin}`);
    } catch (err) {
      setAlta({ abierta: true, enviando: false, error: err.message });
    }
  };

  const handleEdicion = async (e) => {
    e.preventDefault();
    setEdicion({ ...edicion, enviando: true, error: '' });
    try {
      await editar(edicion.prestamista.id, edicion.nombre.trim());
      setEdicion(null);
      avisar('Nombre actualizado');
    } catch (err) {
      setEdicion({ ...edicion, enviando: false, error: err.message });
    }
  };

  const handleConfirmacion = async () => {
    const { accion, prestamista } = confirmacion;
    const ejecutar = { suspender, reactivar, reenviar: reenviarAcceso }[accion];
    setConfirmacion({ ...confirmacion, enviando: true, error: '' });
    try {
      await ejecutar(prestamista.id);
      setConfirmacion(null);
      avisar(CONFIRMACIONES[accion].exito(prestamista));
    } catch (err) {
      setConfirmacion({ ...confirmacion, enviando: false, error: err.message });
    }
  };

  const renderCell = (p, key) => {
    switch (key) {
      case 'nombre':
        return (
          <div>
            <p className="font-medium text-gray-800">{p.nombre}</p>
            <a href={p.url} target="_blank" rel="noreferrer" className="text-xs text-primary-600 hover:underline">
              {p.slug}
            </a>
          </div>
        );
      case 'estado':
        return <StatusBadge status={p.estado} />;
      case 'ultimoAcceso':
        return p.ultimoAcceso ? formatDate(p.ultimoAcceso) : 'Nunca';
      case 'acciones':
        return (
          <div className="flex gap-3 justify-end text-xs font-medium">
            <button
              className="text-gray-600 hover:text-gray-900"
              onClick={() => setEdicion({ prestamista: p, nombre: p.nombre, enviando: false, error: '' })}
            >
              Editar
            </button>
            <button
              className="text-gray-600 hover:text-gray-900"
              onClick={() => setConfirmacion({ accion: 'reenviar', prestamista: p })}
            >
              Reenviar acceso
            </button>
            {p.estado === 'SUSPENDIDO' ? (
              <button
                className="text-primary-600 hover:text-primary-800"
                onClick={() => setConfirmacion({ accion: 'reactivar', prestamista: p })}
              >
                Reactivar
              </button>
            ) : (
              <button
                className="text-red-600 hover:text-red-800"
                onClick={() => setConfirmacion({ accion: 'suspender', prestamista: p })}
              >
                Suspender
              </button>
            )}
          </div>
        );
      default:
        return p[key];
    }
  };

  const textos = confirmacion ? CONFIRMACIONES[confirmacion.accion] : null;

  return (
    <div>
      <div className="flex justify-between items-center mb-6">
        <h2 className="text-2xl font-bold text-gray-800">Prestamistas</h2>
        <Button onClick={() => setAlta({ abierta: true, enviando: false, error: '' })}>Nuevo prestamista</Button>
      </div>

      {exito && (
        <div className="mb-4 bg-green-50 border border-green-200 text-green-700 px-4 py-3 rounded-lg text-sm">
          {exito}
        </div>
      )}
      {error && (
        <div className="mb-4 bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-lg text-sm">{error}</div>
      )}

      <div className="bg-white rounded-xl shadow-sm border border-gray-100">
        {loading && prestamistas.length === 0 ? (
          <p className="text-center py-8 text-gray-500">Cargando...</p>
        ) : (
          <Table columns={COLUMNAS} data={prestamistas} renderCell={renderCell} />
        )}
      </div>

      <Modal
        isOpen={alta.abierta}
        onClose={() => setAlta({ abierta: false, enviando: false, error: '' })}
        title="Nuevo prestamista"
      >
        {alta.abierta && (
          <PrestamistaForm
            onSubmit={handleAlta}
            onCancel={() => setAlta({ abierta: false, enviando: false, error: '' })}
            enviando={alta.enviando}
            error={alta.error}
          />
        )}
      </Modal>

      <Modal isOpen={!!edicion} onClose={() => setEdicion(null)} title="Editar prestamista">
        {edicion && (
          <form onSubmit={handleEdicion} className="space-y-4">
            {edicion.error && (
              <div className="bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-lg text-sm">
                {edicion.error}
              </div>
            )}
            <Input
              label="Nombre del negocio"
              value={edicion.nombre}
              onChange={(e) => setEdicion({ ...edicion, nombre: e.target.value })}
              maxLength={100}
              required
            />
            <p className="text-xs text-gray-500">El slug ({edicion.prestamista.slug}) no se puede cambiar.</p>
            <div className="flex gap-3 justify-end">
              <Button type="button" variant="secondary" onClick={() => setEdicion(null)}>
                Cancelar
              </Button>
              <Button type="submit" disabled={edicion.enviando}>
                {edicion.enviando ? 'Guardando...' : 'Guardar'}
              </Button>
            </div>
          </form>
        )}
      </Modal>

      <Modal isOpen={!!confirmacion} onClose={() => setConfirmacion(null)} title={textos?.titulo}>
        {confirmacion && (
          <div>
            {confirmacion.error && (
              <div className="mb-4 bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-lg text-sm">
                {confirmacion.error}
              </div>
            )}
            <p className="text-gray-600 mb-6">{textos.texto(confirmacion.prestamista)}</p>
            <div className="flex gap-3 justify-end">
              <Button variant="secondary" onClick={() => setConfirmacion(null)}>
                Cancelar
              </Button>
              <Button variant={textos.variante} disabled={confirmacion.enviando} onClick={handleConfirmacion}>
                {confirmacion.enviando ? 'Procesando...' : textos.boton}
              </Button>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}

export default PrestamistasPage;
