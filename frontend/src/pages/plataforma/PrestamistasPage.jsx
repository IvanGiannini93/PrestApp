import { useEffect, useState } from 'react';
import Table from '../../components/common/Table';
import Modal, { AccionesModal } from '../../components/common/Modal';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import StatusBadge from '../../components/common/StatusBadge';
import PrestamistaForm from '../../components/plataforma/PrestamistaForm';
import { usePrestamistas } from '../../hooks/usePrestamistas';
import { useAvisos } from '../../hooks/useAvisos';
import { formatDate } from '../../utils/formatters';
import Alerta from '../../components/common/Alerta';
import Contenido from '../../components/common/Contenido';
import EstadoVacio from '../../components/common/EstadoVacio';
import { Building2 } from 'lucide-react';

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
    variante: 'peligro',
    exito: (p) => `${p.nombre} quedó suspendido`,
  },
  reactivar: {
    titulo: 'Reactivar prestamista',
    texto: (p) => `¿Reactivar a ${p.nombre}? Sus usuarios vuelven a poder entrar.`,
    boton: 'Reactivar',
    variante: 'principal',
    exito: (p) => `${p.nombre} está activo de nuevo`,
  },
  reenviar: {
    titulo: 'Reenviar acceso',
    texto: (p) =>
      `¿Enviarle al admin de ${p.nombre} una contraseña temporal nueva? La actual deja de funcionar y sus sesiones se cierran.`,
    boton: 'Reenviar',
    variante: 'principal',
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
  const { avisar } = useAvisos();
  const [alta, setAlta] = useState({ abierta: false, enviando: false, error: '' });
  const [edicion, setEdicion] = useState(null);
  const [confirmacion, setConfirmacion] = useState(null);

  useEffect(() => {
    fetchPrestamistas();
  }, [fetchPrestamistas]);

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
            <p className="font-medium text-texto">{p.nombre}</p>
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
          <div className="flex gap-1 justify-end">
            <Button
              variant="texto"
              size="sm"
              onClick={() => setEdicion({ prestamista: p, nombre: p.nombre, enviando: false, error: '' })}
            >
              Editar
            </Button>
            <Button variant="texto" size="sm" onClick={() => setConfirmacion({ accion: 'reenviar', prestamista: p })}>
              Reenviar acceso
            </Button>
            {p.estado === 'SUSPENDIDO' ? (
              <Button
                variant="texto"
                size="sm"
                onClick={() => setConfirmacion({ accion: 'reactivar', prestamista: p })}
              >
                Reactivar
              </Button>
            ) : (
              <Button
                variant="textoPeligro"
                size="sm"
                onClick={() => setConfirmacion({ accion: 'suspender', prestamista: p })}
              >
                Suspender
              </Button>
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
        <h2 className="text-2xl font-bold text-texto">Prestamistas</h2>
        <Button onClick={() => setAlta({ abierta: true, enviando: false, error: '' })}>Nuevo prestamista</Button>
      </div>

      <div className="bg-white rounded-xl shadow-sm border border-gray-100">
        <Contenido
          cargando={loading && prestamistas.length === 0}
          error={error}
          onReintentar={fetchPrestamistas}
          vacio={prestamistas.length === 0}
          estadoVacio={
            <EstadoVacio
              icono={Building2}
              titulo="Todavía no hay prestamistas"
              texto="Dalos de alta acá: les llega un mail con su acceso."
              accion={{
                etiqueta: 'Nuevo prestamista',
                onClick: () => setAlta({ abierta: true, enviando: false, error: '' }),
              }}
            />
          }
        >
          <Table columns={COLUMNAS} data={prestamistas} renderCell={renderCell} />
        </Contenido>
      </div>

      <Modal
        isOpen={alta.abierta}
        onClose={() => setAlta({ abierta: false, enviando: false, error: '' })}
        title="Nuevo prestamista"
        variante="formulario"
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

      <Modal isOpen={!!edicion} onClose={() => setEdicion(null)} title="Editar prestamista" variante="formulario">
        {edicion && (
          <form onSubmit={handleEdicion} className="space-y-4">
            {edicion.error && <Alerta tipo="error">{edicion.error}</Alerta>}
            <Input
              label="Nombre del negocio"
              value={edicion.nombre}
              onChange={(e) => setEdicion({ ...edicion, nombre: e.target.value })}
              maxLength={100}
              required
            />
            <p className="text-xs text-texto-secundario">El slug ({edicion.prestamista.slug}) no se puede cambiar.</p>
            <AccionesModal>
              <Button type="button" variant="secundario" onClick={() => setEdicion(null)}>
                Cancelar
              </Button>
              <Button type="submit" disabled={edicion.enviando}>
                {edicion.enviando ? 'Guardando...' : 'Guardar'}
              </Button>
            </AccionesModal>
          </form>
        )}
      </Modal>

      <Modal isOpen={!!confirmacion} onClose={() => setConfirmacion(null)} title={textos?.titulo}>
        {confirmacion && (
          <div>
            {confirmacion.error && (
              <Alerta tipo="error" className="mb-4">
                {confirmacion.error}
              </Alerta>
            )}
            <p className="text-texto-secundario mb-6">{textos.texto(confirmacion.prestamista)}</p>
            <AccionesModal>
              <Button variant="secundario" onClick={() => setConfirmacion(null)}>
                Cancelar
              </Button>
              <Button variant={textos.variante} disabled={confirmacion.enviando} onClick={handleConfirmacion}>
                {confirmacion.enviando ? 'Procesando...' : textos.boton}
              </Button>
            </AccionesModal>
          </div>
        )}
      </Modal>
    </div>
  );
}

export default PrestamistasPage;
