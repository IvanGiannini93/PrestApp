import { useEffect, useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { coincide } from '../../utils/busqueda';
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
import { Ban, Building2, Pencil, Plus, RotateCcw, Search, Send } from 'lucide-react';
import MenuAcciones from '../../components/common/MenuAcciones';

const COLUMNAS = [
  { key: 'nombre', label: 'Prestamista', tarjeta: 'titulo' },
  { key: 'estado', label: 'Estado', tarjeta: 'esquina' },
  { key: 'clientes', label: 'Clientes' },
  { key: 'prestamosActivos', label: 'Préstamos activos' },
  { key: 'ultimoAcceso', label: 'Último ingreso' },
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
 * Mail del admin del prestamista para el formulario: vacío si su usuario no es un mail (el admin heredado, `admin`),
 * para que el campo de mail no bloquee guardar el nombre.
 * @param {Object} p - Prestamista de la lista
 * @returns {string} Mail o vacío
 */
const mailDelAdmin = (p) => (p.emailAdmin?.includes('@') ? p.emailAdmin : '');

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
      const emailAdmin = edicion.emailAdmin.trim().toLowerCase();
      const cambioElMail = emailAdmin !== '' && emailAdmin !== mailDelAdmin(edicion.prestamista);
      // El mail va solo si cambió: un admin viejo puede tener un usuario que no es mail y no tiene que bloquear el nombre.
      await editar(edicion.prestamista.id, {
        nombre: edicion.nombre.trim(),
        emailAdmin: cambioElMail ? emailAdmin : undefined,
      });
      setEdicion(null);
      avisar(cambioElMail ? `Guardado. Le enviamos el acceso a ${emailAdmin}` : 'Cambios guardados');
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
            <a href={p.url} target="_blank" rel="noreferrer" className="text-minimo text-marca hover:underline">
              {p.slug}
            </a>
            {p.emailAdmin && <p className="text-minimo text-texto-secundario break-all">Admin: {p.emailAdmin}</p>}
          </div>
        );
      case 'estado':
        return <StatusBadge status={p.estado} />;
      case 'ultimoAcceso':
        if (p.ultimoAcceso) return formatDate(p.ultimoAcceso);
        // Nunca entró: el reenvío del acceso queda a la vista, sin abrir el menú.
        return (
          <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
            <span className="font-medium text-aviso">Todavía no entró</span>
            <Button
              variant="secundario"
              size="sm"
              icono={Send}
              onClick={(e) => {
                e.stopPropagation();
                setConfirmacion({ accion: 'reenviar', prestamista: p });
              }}
            >
              Reenviar acceso
            </Button>
          </div>
        );
      default:
        return p[key];
    }
  };

  const acciones = (p) => (
    <MenuAcciones
      etiqueta={`Acciones para ${p.nombre}`}
      opciones={[
        {
          etiqueta: 'Editar',
          icono: Pencil,
          onClick: () =>
            setEdicion({
              prestamista: p,
              nombre: p.nombre,
              emailAdmin: mailDelAdmin(p),
              enviando: false,
              error: '',
            }),
        },
        {
          etiqueta: 'Reenviar acceso',
          icono: Send,
          onClick: () => setConfirmacion({ accion: 'reenviar', prestamista: p }),
        },
        p.estado === 'SUSPENDIDO'
          ? {
              etiqueta: 'Reactivar',
              icono: RotateCcw,
              onClick: () => setConfirmacion({ accion: 'reactivar', prestamista: p }),
            }
          : {
              etiqueta: 'Suspender',
              icono: Ban,
              peligro: true,
              onClick: () => setConfirmacion({ accion: 'suspender', prestamista: p }),
            },
      ]}
    />
  );

  const textos = confirmacion ? CONFIRMACIONES[confirmacion.accion] : null;
  const abrirAlta = () => setAlta({ abierta: true, enviando: false, error: '' });

  // Búsqueda en la URL (`?q=`) y orden: primero los que todavía no entraron, después por nombre.
  const [params, setParams] = useSearchParams();
  const buscado = params.get('q') || '';
  const visibles = useMemo(
    () =>
      prestamistas
        .filter((p) => coincide(buscado, [p.nombre, p.slug]))
        .sort((a, b) => Number(!!a.ultimoAcceso) - Number(!!b.ultimoAcceso) || a.nombre.localeCompare(b.nombre, 'es')),
    [prestamistas, buscado]
  );
  const buscar = (texto) => setParams(texto ? { q: texto } : {}, { replace: true });

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-titulo text-texto">Prestamistas</h1>
        <Button icono={Plus} onClick={abrirAlta}>
          Nuevo prestamista
        </Button>
      </div>

      {prestamistas.length > 0 && (
        <Input
          type="busqueda"
          label="Buscar prestamista"
          id="buscar-prestamista"
          placeholder="Nombre o dirección"
          value={buscado}
          onChange={(e) => buscar(e.target.value)}
        />
      )}

      <div className="bg-superficie border border-borde rounded-tarjeta">
        <Contenido
          cargando={loading && prestamistas.length === 0}
          error={error}
          onReintentar={fetchPrestamistas}
          vacio={visibles.length === 0}
          estadoVacio={
            buscado ? (
              <EstadoVacio
                icono={Search}
                titulo={`No hay prestamistas con «${buscado}»`}
                texto="Probá con otra parte del nombre o de la dirección."
                accion={{ etiqueta: 'Ver todos', onClick: () => buscar('') }}
              />
            ) : (
              <EstadoVacio
                icono={Building2}
                titulo="Todavía no hay prestamistas"
                texto="Dalos de alta acá: les llega un mail con su acceso."
                accion={{
                  etiqueta: 'Nuevo prestamista',
                  onClick: abrirAlta,
                }}
              />
            )
          }
        >
          <Table columns={COLUMNAS} data={visibles} renderCell={renderCell} acciones={acciones} />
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
            <Input
              label="Mail del admin"
              type="email"
              value={edicion.emailAdmin}
              onChange={(e) => setEdicion({ ...edicion, emailAdmin: e.target.value })}
              maxLength={50}
              ayuda={`${
                mailDelAdmin(edicion.prestamista) || !edicion.prestamista.emailAdmin
                  ? ''
                  : `Hoy entra con el usuario «${edicion.prestamista.emailAdmin}». `
              }Si lo cambiás, el admin pasa a entrar con el mail nuevo y le enviamos ahí una contraseña temporal. La anterior deja de funcionar.`}
            />
            <p className="text-apoyo text-texto-secundario">
              La dirección web ({edicion.prestamista.slug}) no se puede cambiar.
            </p>
            <AccionesModal>
              <Button type="button" variant="secundario" onClick={() => setEdicion(null)}>
                Cancelar
              </Button>
              <Button type="submit" cargando={edicion.enviando}>
                Guardar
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
            <p className="text-cuerpo text-texto mb-6">{textos.texto(confirmacion.prestamista)}</p>
            <AccionesModal>
              <Button variant="secundario" onClick={() => setConfirmacion(null)}>
                Cancelar
              </Button>
              <Button variant={textos.variante} cargando={confirmacion.enviando} onClick={handleConfirmacion}>
                {textos.boton}
              </Button>
            </AccionesModal>
          </div>
        )}
      </Modal>
    </div>
  );
}

export default PrestamistasPage;
