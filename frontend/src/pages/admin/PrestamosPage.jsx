import { useCallback, useEffect, useState } from 'react';
import { useFormularioNuevo } from '../../hooks/useFormularioNuevo';
import PrestamoForm from '../../components/admin/PrestamoForm';
import PrestamoList from '../../components/admin/PrestamoList';
import PrestamoDetail from '../../components/admin/PrestamoDetail';
import Pagination from '../../components/common/Pagination';
import Tabs from '../../components/common/Tabs';
import Modal from '../../components/common/Modal';
import CancelarPrestamoModal from '../../components/admin/CancelarPrestamoModal';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import { usePrestamos } from '../../hooks/usePrestamos';
import { registrarPago, anularPago } from '../../api/pagoApi';
import { cancelarPrestamo } from '../../api/prestamoApi';
import { getContadoresPrestamos } from '../../api/reporteApi';
import { mensajeDeError } from '../../utils/respuestas';
import { HandCoins, Banknote, SearchX } from 'lucide-react';
import Contenido from '../../components/common/Contenido';
import EstadoVacio from '../../components/common/EstadoVacio';
import { useAvisos } from '../../hooks/useAvisos';
import { formatCurrency } from '../../utils/formatters';

/** Búsqueda inicial: sin filtros. */
const BUSQUEDA_VACIA = { nombre: '', apellido: '', documento: '' };

const TABS = [
  { key: 'ACTIVO', label: 'Activos', vacio: 'No hay préstamos activos' },
  { key: 'EN_MORA', label: 'En Mora', vacio: 'No hay préstamos en mora' },
  { key: 'COMPLETADO', label: 'Completados', vacio: 'Todavía no hay préstamos completados' },
  { key: 'CANCELADO', label: 'Cancelados', vacio: 'No hay préstamos cancelados' },
  { key: 'TODOS', label: 'Todos', vacio: 'Todavía no creaste préstamos' },
];

/**
 * Página de gestión de préstamos (admin) con filtro por estado.
 */
function PrestamosPage() {
  const { prestamos, prestamoActual, loading, error, totalPages, fetchPrestamos, fetchPrestamo, addPrestamo } =
    usePrestamos();
  const { abierto: showForm, abrir: abrirForm, cerrar: cerrarForm } = useFormularioNuevo();
  const [page, setPage] = useState(0);
  const [view, setView] = useState('list');
  const [activeTab, setActiveTab] = useState('ACTIVO');
  const [cancelId, setCancelId] = useState(null);
  const { avisar } = useAvisos();
  const [counters, setCounters] = useState({});
  const [search, setSearch] = useState(BUSQUEDA_VACIA);
  // Filtros que se mandan al backend: siguen a `search` con un debounce, para no pedir en cada tecla.
  const [filtros, setFiltros] = useState(BUSQUEDA_VACIA);

  useEffect(() => {
    const timer = setTimeout(() => {
      setFiltros(search);
      setPage(0);
    }, 300);
    return () => clearTimeout(timer);
  }, [search]);

  useEffect(() => {
    fetchPrestamos(page, 10, activeTab, filtros);
  }, [fetchPrestamos, page, activeTab, filtros]);

  // Los contadores solo cambian al crear, pagar, anular o cancelar: se piden al montar y después de esas acciones,
  // no cada vez que cambia la página, la pestaña o la búsqueda.
  const cargarContadores = useCallback(() => {
    getContadoresPrestamos()
      .then((res) => {
        const data = res.data.data;
        const total = Object.values(data).reduce((sum, v) => sum + v, 0);
        setCounters({ ...data, TODOS: total });
      })
      .catch(() => {});
  }, []);

  useEffect(() => {
    cargarContadores();
  }, [cargarContadores]);

  const hayBusqueda = Object.values(filtros).some((v) => v.trim() !== '');

  const handleTabChange = (tab) => {
    setActiveTab(tab);
    setPage(0);
  };

  // Si falla, el error lo muestra el formulario (no se captura acá).
  const handleCrear = async (data) => {
    const { data: prestamo } = await addPrestamo(data);
    cerrarForm();
    cargarContadores();
    fetchPrestamos(page, 10, activeTab, filtros);
    avisar(
      `Creaste el préstamo de ${formatCurrency(prestamo.monto)} para ${prestamo.clienteNombre} ${prestamo.clienteApellido}`,
      {
        accion: { etiqueta: 'Ver préstamo', onClick: () => handleSelect(prestamo) },
      }
    );
  };

  const handleSelect = (prestamo) => {
    fetchPrestamo(prestamo.id);
    setView('detail');
  };

  // Los errores los muestra el modal de PrestamoDetail: acá no se capturan.
  const handlePagar = async (cuotaId, medioPago) => {
    await registrarPago(cuotaId, medioPago);
    const cuota = prestamoActual.cuotas.find((c) => c.id === cuotaId);
    avisar(
      `Cobraste ${formatCurrency(cuota.monto)} de ${prestamoActual.clienteNombre} ${prestamoActual.clienteApellido}, cuota ${cuota.numeroCuota}`
    );
    fetchPrestamo(prestamoActual.id);
    cargarContadores();
  };

  const handleAnular = async (pagoId, motivo) => {
    await anularPago(pagoId, motivo);
    avisar('Anulaste el pago: la cuota vuelve a quedar impaga');
    fetchPrestamo(prestamoActual.id);
    cargarContadores();
  };

  const handleCancelar = async (prestamoId) => {
    try {
      await cancelarPrestamo(prestamoId);
      avisar('Cancelaste el préstamo');
      cargarContadores();
      setView('list');
      fetchPrestamos(page, 10, activeTab, filtros);
    } catch (err) {
      avisar(mensajeDeError(err, 'No se pudo cancelar el préstamo'), { tipo: 'error' });
    }
  };

  const handleCancelarFromList = (prestamoId) => {
    setCancelId(prestamoId);
  };

  const confirmarCancelacion = async () => {
    if (cancelId) {
      await handleCancelar(cancelId);
      setCancelId(null);
    }
  };

  // Va en las dos vistas: el (+) de la barra inferior puede abrirlo también desde el detalle.
  const formularioNuevo = (
    <Modal isOpen={showForm} onClose={cerrarForm} title="Crear Préstamo" variante="formulario">
      <PrestamoForm onSubmit={handleCrear} loading={loading} />
    </Modal>
  );

  if (view === 'detail' && prestamoActual) {
    return (
      <>
        <PrestamoDetail
          prestamo={prestamoActual}
          onPagar={handlePagar}
          onAnular={handleAnular}
          onCancelar={handleCancelar}
          onBack={() => setView('list')}
        />
        {formularioNuevo}
      </>
    );
  }

  return (
    <div>
      <div className="flex justify-between items-center mb-6">
        <h2 className="text-2xl font-bold text-texto">Préstamos</h2>
        <Button icono={HandCoins} onClick={abrirForm}>
          Nuevo Préstamo
        </Button>
      </div>

      {formularioNuevo}

      {/* Búsqueda + Tabs */}
      <div className="mb-4 space-y-3">
        <div className="grid grid-cols-3 gap-3">
          <Input
            value={search.nombre}
            onChange={(e) => setSearch({ ...search, nombre: e.target.value })}
            placeholder="Nombre"
            aria-label="Buscar por nombre"
          />
          <Input
            value={search.apellido}
            onChange={(e) => setSearch({ ...search, apellido: e.target.value })}
            placeholder="Apellido"
            aria-label="Buscar por apellido"
          />
          <Input
            value={search.documento}
            onChange={(e) => setSearch({ ...search, documento: e.target.value })}
            placeholder="Documento"
            aria-label="Buscar por documento"
          />
        </div>
        <Tabs tabs={TABS} activeTab={activeTab} onChange={handleTabChange} counters={counters} />
      </div>

      <div className="bg-white rounded-xl border border-gray-100 shadow-sm overflow-hidden">
        <Contenido
          cargando={loading}
          error={error}
          onReintentar={() => fetchPrestamos(page, 10, activeTab, filtros)}
          vacio={prestamos.length === 0}
          estadoVacio={
            hayBusqueda ? (
              <EstadoVacio
                icono={SearchX}
                titulo="Ningún préstamo coincide con la búsqueda"
                texto="Probá con otro nombre o documento, o buscá en la pestaña Todos."
              />
            ) : (
              <EstadoVacio
                icono={Banknote}
                titulo={TABS.find((t) => t.key === activeTab).vacio}
                accion={{ etiqueta: 'Nuevo Préstamo', icono: HandCoins, onClick: abrirForm }}
              />
            )
          }
        >
          <PrestamoList prestamos={prestamos} onSelect={handleSelect} onCancelar={handleCancelarFromList} />
        </Contenido>
      </div>
      <Pagination currentPage={page} totalPages={totalPages} onPageChange={setPage} />

      {/* Modal de confirmación de cancelación */}
      <CancelarPrestamoModal isOpen={!!cancelId} onClose={() => setCancelId(null)} onConfirmar={confirmarCancelacion} />
    </div>
  );
}

export default PrestamosPage;
