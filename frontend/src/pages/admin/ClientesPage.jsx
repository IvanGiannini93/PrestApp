import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import ClienteForm from '../../components/admin/ClienteForm';
import ClienteList from '../../components/admin/ClienteList';
import ClienteDetalle from '../../components/admin/ClienteDetalle';
import Button from '../../components/common/Button';
import Pagination from '../../components/common/Pagination';
import { useClientes } from '../../hooks/useClientes';
import Alerta from '../../components/common/Alerta';
import { UserPlus, X } from 'lucide-react';

/**
 * Página de gestión de clientes (admin).
 */
function ClientesPage() {
  const { clientes, loading, error, totalPages, fetchClientes, addCliente } = useClientes();
  const [searchParams] = useSearchParams();
  const [showForm, setShowForm] = useState(searchParams.get('nuevo') === 'true');
  const [successMsg, setSuccessMsg] = useState('');
  const [page, setPage] = useState(0);
  const [seleccionado, setSeleccionado] = useState(null);

  useEffect(() => {
    fetchClientes(page, 10);
  }, [fetchClientes, page]);

  const handleSubmit = async (data) => {
    try {
      await addCliente(data);
      setShowForm(false);
      setSuccessMsg('Cliente registrado exitosamente');
      fetchClientes(page, 10);
      setTimeout(() => setSuccessMsg(''), 3000);
    } catch (err) {
      // error handled by hook
    }
  };

  return (
    <div>
      <div className="flex justify-between items-center mb-6">
        <h2 className="text-2xl font-bold text-texto">Clientes</h2>
        <Button
          variant={showForm ? 'secundario' : 'principal'}
          icono={showForm ? X : UserPlus}
          onClick={() => setShowForm(!showForm)}
        >
          {showForm ? 'Cancelar' : 'Nuevo Cliente'}
        </Button>
      </div>

      {successMsg && (
        <Alerta tipo="exito" className="mb-4">
          {successMsg}
        </Alerta>
      )}
      {error && (
        <Alerta tipo="error" className="mb-4">
          {error}
        </Alerta>
      )}

      {/* Modal para nuevo cliente */}
      {showForm && (
        <div className="fixed inset-0 z-50 flex items-center justify-center">
          <div className="fixed inset-0 bg-black/40 backdrop-blur-sm" onClick={() => setShowForm(false)}></div>
          <div className="relative bg-white rounded-2xl shadow-2xl p-8 w-full max-w-lg mx-4 max-h-[90vh] overflow-y-auto">
            <Button
              variant="texto"
              size="sm"
              icono={X}
              onClick={() => setShowForm(false)}
              aria-label="Cerrar"
              className="absolute top-3 right-3"
            />
            <h3 className="text-lg font-semibold text-texto mb-6">Registrar Cliente</h3>
            <ClienteForm onSubmit={handleSubmit} loading={loading} />
          </div>
        </div>
      )}

      <div className="bg-white rounded-xl border border-gray-100 shadow-sm overflow-hidden">
        <ClienteList clientes={clientes} onSelect={setSeleccionado} />
      </div>
      <Pagination currentPage={page} totalPages={totalPages} onPageChange={setPage} />
      <ClienteDetalle cliente={seleccionado} onClose={() => setSeleccionado(null)} />
    </div>
  );
}

export default ClientesPage;
