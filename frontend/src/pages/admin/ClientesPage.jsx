import { useCallback, useEffect } from 'react';
import { useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { useCarga } from '../../hooks/useCarga';
import { useVolver } from '../../hooks/useVolver';
import { getCliente } from '../../api/clienteApi';
import { useFormularioNuevo } from '../../hooks/useFormularioNuevo';
import ClienteForm from '../../components/admin/ClienteForm';
import ClienteList from '../../components/admin/ClienteList';
import ClienteDetalle from '../../components/admin/ClienteDetalle';
import Button from '../../components/common/Button';
import Modal from '../../components/common/Modal';
import Pagination from '../../components/common/Pagination';
import { useClientes } from '../../hooks/useClientes';
import { UserPlus, Users } from 'lucide-react';
import Contenido from '../../components/common/Contenido';
import EstadoVacio from '../../components/common/EstadoVacio';
import { useAvisos } from '../../hooks/useAvisos';

/**
 * Página de gestión de clientes (admin).
 */
function ClientesPage() {
  const { clientes, loading, error, totalPages, fetchClientes, addCliente } = useClientes();
  const { abierto: showForm, abrir: abrirForm, cerrar: cerrarForm } = useFormularioNuevo();
  const { avisar } = useAvisos();
  const navigate = useNavigate();
  // La página vive en la URL y la ficha abierta en la ruta (`/admin/clientes/:id`): se pueden recargar y compartir.
  const [params, setParams] = useSearchParams();
  const page = Math.max(0, Number(params.get('pagina') || 1) - 1);
  const { id } = useParams();
  const cerrarFicha = useVolver(`/admin/clientes${window.location.search}`);
  const cargarCliente = useCallback(
    () => (id ? getCliente(id).then((res) => res.data.data) : Promise.resolve(null)),
    [id]
  );
  const { datos: seleccionado, error: errorCliente } = useCarga(cargarCliente, 'No se pudo abrir el cliente');

  useEffect(() => {
    if (!errorCliente) return;
    avisar(errorCliente, { tipo: 'error' });
    navigate(`/admin/clientes${window.location.search}`, { replace: true });
  }, [errorCliente, avisar, navigate]);

  const cambiarPagina = (nueva) => {
    const nuevos = new URLSearchParams(params);
    if (nueva > 0) nuevos.set('pagina', String(nueva + 1));
    else nuevos.delete('pagina');
    setParams(nuevos);
  };
  const abrirFicha = (cliente) => navigate(`/admin/clientes/${cliente.id}${window.location.search}`);

  useEffect(() => {
    fetchClientes(page, 10);
  }, [fetchClientes, page]);

  // Si falla, el error lo muestra el formulario, junto al campo (no se captura acá).
  const handleSubmit = async (data) => {
    await addCliente(data);
    cerrarForm();
    fetchClientes(page, 10);
    avisar(`Registraste a ${data.nombre} ${data.apellido}`);
  };

  return (
    <div>
      <div className="flex justify-between items-center mb-6">
        <h2 className="text-2xl font-bold text-texto">Clientes</h2>
        <Button icono={UserPlus} onClick={abrirForm}>
          Nuevo Cliente
        </Button>
      </div>

      {/* Modal para nuevo cliente */}
      <Modal isOpen={showForm} onClose={cerrarForm} title="Registrar Cliente" variante="formulario">
        <ClienteForm onSubmit={handleSubmit} loading={loading} />
      </Modal>

      <div className="bg-white rounded-xl border border-gray-100 shadow-sm overflow-hidden">
        <Contenido
          cargando={loading}
          error={error}
          onReintentar={() => fetchClientes(page, 10)}
          vacio={clientes.length === 0}
          estadoVacio={
            <EstadoVacio
              icono={Users}
              titulo="Todavía no cargaste clientes"
              texto="Cargá a tus clientes para poder darles préstamos e invitarlos al portal."
              accion={{ etiqueta: 'Nuevo Cliente', icono: UserPlus, onClick: abrirForm }}
            />
          }
        >
          <ClienteList clientes={clientes} onSelect={abrirFicha} />
        </Contenido>
      </div>
      <Pagination currentPage={page} totalPages={totalPages} onPageChange={cambiarPagina} />
      <ClienteDetalle cliente={id ? seleccionado : null} onClose={cerrarFicha} />
    </div>
  );
}

export default ClientesPage;
