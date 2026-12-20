import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Banknote, HandCoins, SearchX } from 'lucide-react';
import { useFormularioNuevo } from '../../hooks/useFormularioNuevo';
import { usePrestamos } from '../../hooks/usePrestamos';
import { useAvisos } from '../../hooks/useAvisos';
import PrestamoForm from '../../components/admin/PrestamoForm';
import PrestamoList from '../../components/admin/PrestamoList';
import Pagination from '../../components/common/Pagination';
import Tabs from '../../components/common/Tabs';
import Modal from '../../components/common/Modal';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Contenido from '../../components/common/Contenido';
import EstadoVacio from '../../components/common/EstadoVacio';
import { getContadoresPrestamos } from '../../api/reporteApi';
import { formatCurrency, nombreDelCliente } from '../../utils/formatters';

const TABS = [
  { key: 'ACTIVO', label: 'En curso', vacio: 'No hay préstamos en curso' },
  { key: 'EN_MORA', label: 'Atrasados', vacio: 'Nadie está atrasado' },
  { key: 'COMPLETADO', label: 'Terminados', vacio: 'Todavía no terminó ningún préstamo' },
  { key: 'CANCELADO', label: 'Cancelados', vacio: 'No hay préstamos cancelados' },
];

/** Filas por página. */
const TAMANO = 10;

/** Órdenes del listado: valor en la URL (`orden`) → el del backend. Sin parámetro, los más recientes. */
const ORDENES = { recientes: 'RECIENTES', vencimiento: 'VENCIMIENTO' };

/**
 * Préstamos del admin: un buscador que busca en todos los estados mientras se escribe, filtros por estado y orden
 * (recientes o próximo vencimiento). Filtro, búsqueda, orden y página viven en la URL (`estado`, `q`, `orden`,
 * `pagina`): recargar o volver del detalle deja la lista como estaba.
 */
function PrestamosPage() {
  const { prestamos, loading, error, totalPages, fetchPrestamos, addPrestamo } = usePrestamos();
  const { abierto: showForm, abrir: abrirForm, cerrar: cerrarForm } = useFormularioNuevo();
  const navigate = useNavigate();
  const { avisar } = useAvisos();
  const [params, setParams] = useSearchParams();
  const estado = TABS.some((t) => t.key === params.get('estado')) ? params.get('estado') : 'ACTIVO';
  const page = Math.max(0, Number(params.get('pagina') || 1) - 1);
  const busqueda = params.get('q') || '';
  const orden = ORDENES[params.get('orden')] ? params.get('orden') : 'recientes';
  // Desde la ficha de un cliente el formulario se abre con él elegido (`?nuevo=true&cliente=<id>`).
  const clienteInicial = params.get('cliente') || '';
  // Lo que se escribe; pasa a la URL (y al backend) con un debounce, para no pedir en cada tecla.
  const [texto, setTexto] = useState(busqueda);
  const [counters, setCounters] = useState({});
  const buscando = busqueda.trim() !== '';

  /**
   * Cambia parámetros de la URL. Cambiar filtro o página suma una entrada al historial; escribir no.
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
      if ((new URLSearchParams(window.location.search).get('q') || '') === texto) return;
      cambiarUrl({ q: texto, pagina: '' }, true);
    }, 300);
    return () => clearTimeout(timer);
  }, [texto, cambiarUrl]);

  // Si la URL cambia por fuera del buscador (atrás, adelante), el texto la sigue.
  useEffect(() => {
    setTexto(busqueda);
  }, [busqueda]);

  // Con búsqueda se busca en todos los estados: «Carlos» aparece aunque esté atrasado o terminado.
  const estadoPedido = buscando ? 'TODOS' : estado;
  const recargarLista = useCallback(
    () => fetchPrestamos(page, TAMANO, estadoPedido, busqueda, ORDENES[orden]),
    [fetchPrestamos, page, estadoPedido, busqueda, orden]
  );

  useEffect(() => {
    recargarLista();
  }, [recargarLista]);

  // Los contadores solo cambian al crear, cobrar o cancelar: se piden al montar y al crear.
  const cargarContadores = useCallback(() => {
    getContadoresPrestamos()
      .then((res) => setCounters(res.data.data))
      .catch(() => {});
  }, []);

  useEffect(() => {
    cargarContadores();
  }, [cargarContadores]);

  const cambiarEstado = (nuevo) => {
    setTexto('');
    cambiarUrl({ estado: nuevo === 'ACTIVO' ? '' : nuevo, q: '', pagina: '' });
  };
  const cambiarOrden = (e) => cambiarUrl({ orden: e.target.value === 'recientes' ? '' : e.target.value, pagina: '' });
  const cambiarPagina = (nueva) => cambiarUrl({ pagina: nueva > 0 ? String(nueva + 1) : '' });
  const abrirDetalle = (prestamo) => navigate(`/admin/prestamos/${prestamo.id}`);

  const cerrarFormulario = () => {
    cerrarForm();
    if (clienteInicial) cambiarUrl({ cliente: '' }, true);
  };

  // Si falla, el error lo muestra el formulario (no se captura acá).
  const handleCrear = async (data) => {
    const { data: prestamo } = await addPrestamo(data);
    cerrarFormulario();
    cargarContadores();
    recargarLista();
    avisar(`Creaste el préstamo de ${formatCurrency(prestamo.monto)} para ${nombreDelCliente(prestamo)}`, {
      accion: { etiqueta: 'Ver préstamo', onClick: () => abrirDetalle(prestamo) },
    });
  };

  return (
    <div className="max-w-5xl space-y-4">
      <div className="flex items-center justify-between gap-3">
        <h1 className="text-titulo text-texto">Préstamos</h1>
        <Button icono={HandCoins} onClick={abrirForm}>
          Nuevo préstamo
        </Button>
      </div>

      <Modal isOpen={showForm} onClose={cerrarFormulario} title="Nuevo préstamo" variante="formulario">
        <PrestamoForm key={clienteInicial} onSubmit={handleCrear} loading={loading} clienteInicial={clienteInicial} />
      </Modal>

      <div className="space-y-3">
        <Input
          type="busqueda"
          value={texto}
          onChange={(e) => setTexto(e.target.value)}
          placeholder="Buscar por nombre, apellido, comercio o documento"
          aria-label="Buscar préstamos por nombre, apellido, comercio o documento"
        />
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div className="min-w-0 flex-1">
            {buscando ? (
              <p className="text-apoyo text-texto-secundario" aria-live="polite">
                Buscando «{busqueda}» en todos los préstamos.
              </p>
            ) : (
              <Tabs tabs={TABS} activeTab={estado} onChange={cambiarEstado} counters={counters} />
            )}
          </div>
          <div className="w-full sm:w-56">
            <Input as="select" label="Ordenar por" id="orden" value={orden} onChange={cambiarOrden}>
              <option value="recientes">Más recientes</option>
              <option value="vencimiento">Próximo vencimiento</option>
            </Input>
          </div>
        </div>
      </div>

      <div className="bg-superficie border border-borde rounded-tarjeta overflow-hidden">
        <Contenido
          cargando={loading}
          error={error}
          onReintentar={recargarLista}
          vacio={prestamos.length === 0}
          estadoVacio={
            buscando ? (
              <EstadoVacio
                icono={SearchX}
                titulo="Ningún préstamo coincide con la búsqueda"
                texto="Probá con el nombre, el apellido, el comercio o el documento del cliente."
              />
            ) : (
              <EstadoVacio
                icono={Banknote}
                titulo={TABS.find((t) => t.key === estado).vacio}
                accion={
                  estado === 'ACTIVO' ? { etiqueta: 'Nuevo préstamo', icono: HandCoins, onClick: abrirForm } : undefined
                }
              />
            )
          }
        >
          <PrestamoList prestamos={prestamos} onSelect={abrirDetalle} />
        </Contenido>
      </div>
      <Pagination currentPage={page} totalPages={totalPages} onPageChange={cambiarPagina} />
    </div>
  );
}

export default PrestamosPage;
