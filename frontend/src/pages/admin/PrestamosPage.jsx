import { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import PrestamoForm from '../../components/admin/PrestamoForm';
import PrestamoList from '../../components/admin/PrestamoList';
import PrestamoDetail from '../../components/admin/PrestamoDetail';
import Pagination from '../../components/common/Pagination';
import Tabs from '../../components/common/Tabs';
import Modal from '../../components/common/Modal';
import Button from '../../components/common/Button';
import { usePrestamos } from '../../hooks/usePrestamos';
import { registrarPago, anularPago } from '../../api/pagoApi';
import { cancelarPrestamo } from '../../api/prestamoApi';
import { getContadoresPrestamos } from '../../api/reporteApi';
import Alerta from '../../components/common/Alerta';
import { mensajeDeError } from '../../utils/respuestas';
import { HandCoins, X } from 'lucide-react';
import AccionCircular from '../../components/common/AccionCircular';

/** Búsqueda inicial: sin filtros. */
const BUSQUEDA_VACIA = { nombre: '', apellido: '', documento: '' };

const TABS = [
  { key: 'ACTIVO', label: 'Activos' },
  { key: 'EN_MORA', label: 'En Mora' },
  { key: 'COMPLETADO', label: 'Completados' },
  { key: 'CANCELADO', label: 'Cancelados' },
  { key: 'TODOS', label: 'Todos' },
];

/**
 * Página de gestión de préstamos (admin) con filtro por estado.
 */
function PrestamosPage() {
  const { prestamos, prestamoActual, loading, error, totalPages, fetchPrestamos, fetchPrestamo, addPrestamo } =
    usePrestamos();
  const [searchParams] = useSearchParams();
  const [showForm, setShowForm] = useState(searchParams.get('nuevo') === 'true');
  const [page, setPage] = useState(0);
  const [view, setView] = useState('list');
  const [activeTab, setActiveTab] = useState('ACTIVO');
  const [cancelId, setCancelId] = useState(null);
  // Error de una acción (cancelar): el hook solo maneja los errores de carga y alta.
  const [errorAccion, setErrorAccion] = useState('');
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

  const handleTabChange = (tab) => {
    setActiveTab(tab);
    setPage(0);
  };

  const handleCrear = async (data) => {
    try {
      await addPrestamo(data);
      setShowForm(false);
      cargarContadores();
      fetchPrestamos(page, 10, activeTab, filtros);
    } catch (err) {
      /* handled by hook */
    }
  };

  const handleSelect = (prestamo) => {
    setErrorAccion('');
    fetchPrestamo(prestamo.id);
    setView('detail');
  };

  // Los errores los muestra el modal de PrestamoDetail: acá no se capturan.
  const handlePagar = async (cuotaId, medioPago) => {
    await registrarPago(cuotaId, medioPago);
    fetchPrestamo(prestamoActual.id);
    cargarContadores();
  };

  const handleAnular = async (pagoId, motivo) => {
    await anularPago(pagoId, motivo);
    fetchPrestamo(prestamoActual.id);
    cargarContadores();
  };

  const handleCancelar = async (prestamoId) => {
    setErrorAccion('');
    try {
      await cancelarPrestamo(prestamoId);
      cargarContadores();
      setView('list');
      fetchPrestamos(page, 10, activeTab, filtros);
    } catch (err) {
      setErrorAccion(mensajeDeError(err, 'No se pudo cancelar el préstamo'));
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

  if (view === 'detail' && prestamoActual) {
    return (
      <>
        {errorAccion && (
          <Alerta tipo="error" className="mb-4">
            {errorAccion}
          </Alerta>
        )}
        <PrestamoDetail
          prestamo={prestamoActual}
          onPagar={handlePagar}
          onAnular={handleAnular}
          onCancelar={handleCancelar}
          onBack={() => {
            setErrorAccion('');
            setView('list');
          }}
        />
      </>
    );
  }

  return (
    <div>
      <div className="flex justify-between items-center mb-6">
        <h2 className="text-2xl font-bold text-texto">Préstamos</h2>
        <AccionCircular
          icono={showForm ? X : HandCoins}
          etiqueta={showForm ? 'Cancelar' : 'Nuevo Préstamo'}
          onClick={() => setShowForm(!showForm)}
        />
      </div>

      {error && (
        <Alerta tipo="error" className="mb-4">
          {error}
        </Alerta>
      )}
      {errorAccion && (
        <Alerta tipo="error" className="mb-4">
          {errorAccion}
        </Alerta>
      )}

      {/* Modal para nuevo préstamo */}
      {showForm && (
        <div className="fixed inset-0 z-50 flex items-center justify-center">
          <div className="fixed inset-0 bg-black/40 backdrop-blur-sm" onClick={() => setShowForm(false)}></div>
          <div className="relative bg-white rounded-2xl shadow-2xl p-8 w-full max-w-lg mx-4 max-h-[90vh] overflow-y-auto">
            <button
              onClick={() => setShowForm(false)}
              className="absolute top-4 right-4 text-texto-secundario hover:text-texto-secundario"
              aria-label="Cerrar"
            >
              <X size={24} aria-hidden="true" />
            </button>
            <h3 className="text-lg font-semibold text-texto mb-6">Crear Préstamo</h3>
            <PrestamoForm onSubmit={handleCrear} loading={loading} />
          </div>
        </div>
      )}

      {/* Búsqueda + Tabs */}
      <div className="mb-4 space-y-3">
        <div className="grid grid-cols-3 gap-3">
          <input
            type="text"
            value={search.nombre}
            onChange={(e) => setSearch({ ...search, nombre: e.target.value })}
            placeholder="Nombre"
            className="px-3 py-2 border border-gray-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-primary-500 focus:border-transparent"
          />
          <input
            type="text"
            value={search.apellido}
            onChange={(e) => setSearch({ ...search, apellido: e.target.value })}
            placeholder="Apellido"
            className="px-3 py-2 border border-gray-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-primary-500 focus:border-transparent"
          />
          <input
            type="text"
            value={search.documento}
            onChange={(e) => setSearch({ ...search, documento: e.target.value })}
            placeholder="Documento"
            className="px-3 py-2 border border-gray-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-primary-500 focus:border-transparent"
          />
        </div>
        <Tabs tabs={TABS} activeTab={activeTab} onChange={handleTabChange} counters={counters} />
      </div>

      <div className="bg-white rounded-xl border border-gray-100 shadow-sm overflow-hidden">
        <PrestamoList prestamos={prestamos} onSelect={handleSelect} onCancelar={handleCancelarFromList} />
      </div>
      <Pagination currentPage={page} totalPages={totalPages} onPageChange={setPage} />

      {/* Modal de confirmación de cancelación */}
      <Modal isOpen={!!cancelId} onClose={() => setCancelId(null)} title="Cancelar Préstamo">
        <p className="text-texto-secundario mb-2">¿Estás seguro que querés cancelar este préstamo?</p>
        <p className="text-sm text-texto-secundario mb-6">
          Las cuotas pendientes se marcarán como canceladas. Esta acción no se puede deshacer.
        </p>
        <div className="flex gap-3 justify-end">
          <Button variant="secondary" onClick={() => setCancelId(null)}>
            Volver
          </Button>
          <Button variant="danger" onClick={confirmarCancelacion}>
            Confirmar Cancelación
          </Button>
        </div>
      </Modal>
    </div>
  );
}

export default PrestamosPage;
