import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { HandCoins, QrCode, SearchX, UserPlus, Users } from 'lucide-react';
import { useCarga } from '../../hooks/useCarga';
import { useFormularioNuevo } from '../../hooks/useFormularioNuevo';
import { createCliente, getTodosLosClientes } from '../../api/clienteApi';
import { coincide } from '../../utils/busqueda';
import ClienteForm from '../../components/admin/ClienteForm';
import ClienteList from '../../components/admin/ClienteList';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Modal, { AccionesModal } from '../../components/common/Modal';
import Pagination from '../../components/common/Pagination';
import Contenido from '../../components/common/Contenido';
import EstadoVacio from '../../components/common/EstadoVacio';

/** Filas por página. */
const TAMANO = 20;

/**
 * Clientes del admin en orden alfabético, con un buscador (nombre, comercio o documento, sin tildes) que filtra
 * mientras se escribe. Búsqueda y página viven en la URL (`q`, `pagina`). Tocar un cliente abre su ficha.
 */
function ClientesPage() {
  const {
    datos: clientes,
    cargando,
    error,
    recargar,
  } = useCarga(getTodosLosClientes, 'No se pudieron cargar los clientes');
  const { abierto: showForm, abrir: abrirForm, cerrar: cerrarForm } = useFormularioNuevo();
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const busqueda = params.get('q') || '';
  const page = Math.max(0, Number(params.get('pagina') || 1) - 1);
  const [texto, setTexto] = useState(busqueda);
  const [creado, setCreado] = useState(null);
  const [guardando, setGuardando] = useState(false);

  // Lo escrito pasa a la URL sin sumar entradas al historial.
  useEffect(() => {
    if (texto === busqueda) return;
    setParams(
      (previos) => {
        const nuevos = new URLSearchParams(previos);
        if (texto) nuevos.set('q', texto);
        else nuevos.delete('q');
        nuevos.delete('pagina');
        return nuevos;
      },
      { replace: true }
    );
  }, [texto, busqueda, setParams]);

  const filtrados = (clientes || []).filter((c) => coincide(busqueda, [c.nombreCompleto, c.razonSocial, c.documento]));
  const totalPages = Math.ceil(filtrados.length / TAMANO);
  const visibles = filtrados.slice(page * TAMANO, (page + 1) * TAMANO);

  const cambiarPagina = (nueva) => {
    const nuevos = new URLSearchParams(params);
    if (nueva > 0) nuevos.set('pagina', String(nueva + 1));
    else nuevos.delete('pagina');
    setParams(nuevos);
  };

  // Si falla, el error lo muestra el formulario, junto al campo (no se captura acá).
  const handleSubmit = async (data) => {
    setGuardando(true);
    try {
      const cliente = (await createCliente(data)).data.data;
      cerrarForm();
      recargar();
      setCreado(cliente);
    } finally {
      setGuardando(false);
    }
  };

  const irA = (ruta) => {
    setCreado(null);
    navigate(ruta);
  };

  return (
    <div className="max-w-5xl space-y-4">
      <div className="flex items-center justify-between gap-3">
        <h1 className="text-titulo text-texto">Clientes</h1>
        <Button icono={UserPlus} onClick={abrirForm}>
          Nuevo cliente
        </Button>
      </div>

      <Modal isOpen={showForm} onClose={cerrarForm} title="Nuevo cliente" variante="formulario">
        <ClienteForm onSubmit={handleSubmit} loading={guardando} />
      </Modal>

      <Modal
        isOpen={!!creado}
        onClose={() => setCreado(null)}
        title={`Registraste a ${creado?.nombreCompleto || creado?.razonSocial || ''}`}
      >
        <p className="text-cuerpo text-texto-secundario">
          {creado?.email
            ? `Le mandamos el acceso al portal a ${creado.email}.`
            : 'No tiene email: para que entre al portal, mandale la invitación desde su ficha.'}{' '}
          ¿Qué querés hacer ahora?
        </p>
        <AccionesModal>
          <Button variant="secundario" icono={QrCode} onClick={() => irA(`/admin/clientes/${creado.id}#invitacion`)}>
            Invitar al portal
          </Button>
          <Button icono={HandCoins} onClick={() => irA(`/admin/prestamos?nuevo=true&cliente=${creado.id}`)}>
            Crear préstamo
          </Button>
        </AccionesModal>
      </Modal>

      <Input
        type="busqueda"
        value={texto}
        onChange={(e) => setTexto(e.target.value)}
        placeholder="Buscar por nombre, comercio o documento"
        aria-label="Buscar clientes por nombre, comercio o documento"
      />

      <div className="bg-superficie border border-borde rounded-tarjeta overflow-hidden">
        <Contenido
          cargando={cargando}
          error={error}
          onReintentar={recargar}
          vacio={clientes && visibles.length === 0}
          estadoVacio={
            busqueda ? (
              <EstadoVacio
                icono={SearchX}
                titulo="Ningún cliente coincide con la búsqueda"
                texto="Probá con el nombre, el comercio o el documento."
              />
            ) : (
              <EstadoVacio
                icono={Users}
                titulo="Todavía no cargaste clientes"
                texto="Cargá a tus clientes para poder darles préstamos e invitarlos al portal."
                accion={{ etiqueta: 'Nuevo cliente', icono: UserPlus, onClick: abrirForm }}
              />
            )
          }
        >
          <ClienteList clientes={visibles} onSelect={(c) => navigate(`/admin/clientes/${c.id}`)} />
        </Contenido>
      </div>
      <Pagination currentPage={page} totalPages={totalPages} onPageChange={cambiarPagina} />
    </div>
  );
}

export default ClientesPage;
