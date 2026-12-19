import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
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
  const [searchParams] = useSearchParams();
  const [showForm, setShowForm] = useState(searchParams.get('nuevo') === 'true');
  const { avisar } = useAvisos();
  const [page, setPage] = useState(0);
  const [seleccionado, setSeleccionado] = useState(null);

  useEffect(() => {
    fetchClientes(page, 10);
  }, [fetchClientes, page]);

  // Si falla, el error lo muestra el formulario, junto al campo (no se captura acá).
  const handleSubmit = async (data) => {
    await addCliente(data);
    setShowForm(false);
    fetchClientes(page, 10);
    avisar(`Registraste a ${data.nombre} ${data.apellido}`);
  };

  return (
    <div>
      <div className="flex justify-between items-center mb-6">
        <h2 className="text-2xl font-bold text-texto">Clientes</h2>
        <Button icono={UserPlus} onClick={() => setShowForm(true)}>
          Nuevo Cliente
        </Button>
      </div>

      {/* Modal para nuevo cliente */}
      <Modal isOpen={showForm} onClose={() => setShowForm(false)} title="Registrar Cliente" variante="formulario">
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
              accion={{ etiqueta: 'Nuevo Cliente', icono: UserPlus, onClick: () => setShowForm(true) }}
            />
          }
        >
          <ClienteList clientes={clientes} onSelect={setSeleccionado} />
        </Contenido>
      </div>
      <Pagination currentPage={page} totalPages={totalPages} onPageChange={setPage} />
      <ClienteDetalle cliente={seleccionado} onClose={() => setSeleccionado(null)} />
    </div>
  );
}

export default ClientesPage;
