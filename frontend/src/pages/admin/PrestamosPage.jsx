import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useFormularioNuevo } from '../../hooks/useFormularioNuevo';
import PrestamoForm from '../../components/admin/PrestamoForm';
import PrestamoList from '../../components/admin/PrestamoList';
import Pagination from '../../components/common/Pagination';
import Tabs from '../../components/common/Tabs';
import Modal from '../../components/common/Modal';
import CancelarPrestamoModal from '../../components/admin/CancelarPrestamoModal';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import { usePrestamos } from '../../hooks/usePrestamos';
import { cancelarPrestamo } from '../../api/prestamoApi';
import { getContadoresPrestamos } from '../../api/reporteApi';
import { mensajeDeError } from '../../utils/respuestas';
import { HandCoins, Banknote, SearchX } from 'lucide-react';
import Contenido from '../../components/common/Contenido';
import EstadoVacio from '../../components/common/EstadoVacio';
import { useAvisos } from '../../hooks/useAvisos';
import { formatCurrency } from '../../utils/formatters';

/** Campos de búsqueda: cada uno es un parámetro de la URL. */
const CAMPOS_DE_BUSQUEDA = ['nombre', 'apellido', 'documento'];

/**
 * Búsqueda escrita en la URL.
 * @param {URLSearchParams} params - Parámetros de la URL
 * @returns {{ nombre: string, apellido: string, documento: string }} Búsqueda
 */
const busquedaDe = (params) => Object.fromEntries(CAMPOS_DE_BUSQUEDA.map((c) => [c, params.get(c) || '']));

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
  const { prestamos, loading, error, totalPages, fetchPrestamos, addPrestamo } = usePrestamos();
  const { abierto: showForm, abrir: abrirForm, cerrar: cerrarForm } = useFormularioNuevo();
  const navigate = useNavigate();
  // Pestaña, búsqueda y página viven en la URL: recargar o volver del detalle deja la lista como estaba.
  const [params, setParams] = useSearchParams();
  const activeTab = TABS.some((t) => t.key === params.get('estado')) ? params.get('estado') : 'ACTIVO';
  const page = Math.max(0, Number(params.get('pagina') || 1) - 1);
  const filtrosUrl = params.toString();
  const [aCancelar, setACancelar] = useState(null);
  const { avisar } = useAvisos();
  const [counters, setCounters] = useState({});
  // Lo que se escribe; pasa a la URL (y al backend) con un debounce, para no pedir en cada tecla.
  const [search, setSearch] = useState(() => busquedaDe(params));
  const filtros = busquedaDe(params);

  /**
   * Cambia parámetros de la URL. Cambiar pestaña o página suma una entrada al historial; escribir no.
   * @param {Object} cambios - Parámetro → valor (vacío lo saca)
   * @param {boolean} reemplazar - Reemplaza la entrada actual del historial
   */
  const cambiarUrl = useCallback(
    (cambios, reemplazar = false) => {
      setParams(
        (previos) => {
          const nuevos = new URLSearchParams(previos);
          Object.entries(cambios).forEach(([clave, valor]) =>
            valor ? nuevos.set(clave, valor) : nuevos.delete(clave)
          );
          return nuevos;
        },
        { replace: reemplazar }
      );
    },
    [setParams]
  );

  useEffect(() => {
    const timer = setTimeout(() => {
      const actual = busquedaDe(new URLSearchParams(window.location.search));
      if (CAMPOS_DE_BUSQUEDA.every((c) => actual[c] === search[c])) return;
      cambiarUrl({ ...search, pagina: '' }, true);
    }, 300);
    return () => clearTimeout(timer);
  }, [search, cambiarUrl]);

  // Si la URL cambia por fuera del buscador (atrás, adelante), el texto la sigue.
  useEffect(() => {
    const enUrl = busquedaDe(new URLSearchParams(filtrosUrl));
    setSearch((actual) => (CAMPOS_DE_BUSQUEDA.every((c) => actual[c] === enUrl[c]) ? actual : enUrl));
  }, [filtrosUrl]);

  useEffect(() => {
    fetchPrestamos(page, 10, activeTab, busquedaDe(new URLSearchParams(filtrosUrl)));
  }, [fetchPrestamos, page, activeTab, filtrosUrl]);

  const recargarLista = () => fetchPrestamos(page, 10, activeTab, filtros);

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

  const handleTabChange = (tab) => cambiarUrl({ estado: tab === 'ACTIVO' ? '' : tab, pagina: '' });
  const cambiarPagina = (nueva) => cambiarUrl({ pagina: nueva > 0 ? String(nueva + 1) : '' });

  // Si falla, el error lo muestra el formulario (no se captura acá).
  const handleCrear = async (data) => {
    const { data: prestamo } = await addPrestamo(data);
    cerrarForm();
    cargarContadores();
    recargarLista();
    avisar(
      `Creaste el préstamo de ${formatCurrency(prestamo.monto)} para ${prestamo.clienteNombre} ${prestamo.clienteApellido}`,
      {
        accion: { etiqueta: 'Ver préstamo', onClick: () => handleSelect(prestamo) },
      }
    );
  };

  const handleSelect = (prestamo) => navigate(`/admin/prestamos/${prestamo.id}`);

  const handleCancelar = async (prestamoId) => {
    try {
      await cancelarPrestamo(prestamoId);
      avisar('Cancelaste el préstamo');
      cargarContadores();
      recargarLista();
    } catch (err) {
      avisar(mensajeDeError(err, 'No se pudo cancelar el préstamo'), { tipo: 'error' });
    }
  };

  const handleCancelarFromList = (prestamo) => {
    setACancelar(prestamo);
  };

  const confirmarCancelacion = async () => {
    if (aCancelar) {
      await handleCancelar(aCancelar.id);
      setACancelar(null);
    }
  };

  return (
    <div>
      <div className="flex justify-between items-center mb-6">
        <h2 className="text-2xl font-bold text-texto">Préstamos</h2>
        <Button icono={HandCoins} onClick={abrirForm}>
          Nuevo Préstamo
        </Button>
      </div>

      <Modal isOpen={showForm} onClose={cerrarForm} title="Crear Préstamo" variante="formulario">
        <PrestamoForm onSubmit={handleCrear} loading={loading} />
      </Modal>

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
          onReintentar={recargarLista}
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
      <Pagination currentPage={page} totalPages={totalPages} onPageChange={cambiarPagina} />

      {/* Modal de confirmación de cancelación */}
      <CancelarPrestamoModal
        prestamo={aCancelar}
        onClose={() => setACancelar(null)}
        onConfirmar={confirmarCancelacion}
      />
    </div>
  );
}

export default PrestamosPage;
