import { useCallback, useEffect, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, HandCoins, MessageCircle, Pencil, Phone } from 'lucide-react';
import { useCarga } from '../../hooks/useCarga';
import { useVolver } from '../../hooks/useVolver';
import { getCliente, updateCliente } from '../../api/clienteApi';
import { getPrestamos } from '../../api/prestamoApi';
import { contenidoDePagina } from '../../utils/respuestas';
import { enlaceWhatsApp, formatCurrency, formatDate } from '../../utils/formatters';
import Button from '../../components/common/Button';
import Contenido from '../../components/common/Contenido';
import Esqueleto from '../../components/common/Esqueleto';
import StatusBadge from '../../components/common/StatusBadge';
import InvitacionCliente from '../../components/admin/InvitacionCliente';
import ClienteForm from '../../components/admin/ClienteForm';
import Modal from '../../components/common/Modal';

/** Estados de un préstamo que todavía debe. */
const VIGENTES = ['ACTIVO', 'EN_MORA'];

/**
 * Cliente con sus préstamos. El backend busca el documento con «contiene»: se quedan solo los de este cliente.
 * @param {string} id - ID del cliente
 * @returns {Promise<{ cliente: Object, prestamos: Array }>} Ficha
 */
const cargarFicha = async (id) => {
  const cliente = (await getCliente(id)).data.data;
  const pagina = (await getPrestamos(0, 100, 'TODOS', { q: cliente.documento })).data.data;
  const prestamos = contenidoDePagina(pagina).filas.filter((p) => p.clienteId === cliente.id);
  return { cliente, prestamos };
};

/**
 * Ficha del cliente (`/admin/clientes/:id`): cuánto debe en total, sus préstamos, Llamar, WhatsApp, «Nuevo préstamo»
 * con el cliente ya elegido, «Editar datos», si ya entró al portal y la invitación.
 */
function ClienteFichaPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const volver = useVolver('/admin/clientes');
  const cargar = useCallback(() => cargarFicha(id), [id]);
  const { datos, cargando, error, recargar } = useCarga(cargar, 'No se pudo abrir el cliente');
  const { hash } = useLocation();
  const [editando, setEditando] = useState(false);
  const [guardando, setGuardando] = useState(false);

  const guardar = async (form) => {
    setGuardando(true);
    try {
      await updateCliente(id, form);
      setEditando(false);
      recargar();
    } finally {
      setGuardando(false);
    }
  };

  // «Invitar al portal» (después del alta) entra con #invitacion: se baja hasta ahí cuando la ficha ya cargó.
  useEffect(() => {
    if (datos && hash) document.querySelector(hash)?.scrollIntoView({ block: 'start' });
  }, [datos, hash]);

  if (!datos) {
    return (
      <Contenido
        cargando={cargando}
        error={error}
        onReintentar={recargar}
        esqueleto={<Esqueleto filas={3} alto="h-32" />}
      />
    );
  }

  const { cliente, prestamos } = datos;
  const nombre = cliente.nombreCompleto || cliente.razonSocial;
  const deuda = prestamos
    .filter((p) => VIGENTES.includes(p.estado))
    .reduce((suma, p) => suma + Number(p.saldoRestante), 0);

  return (
    <div className="max-w-3xl space-y-4">
      <Button variant="texto" icono={ArrowLeft} onClick={volver} className="-ml-4">
        Clientes
      </Button>

      <section className="bg-superficie border border-borde rounded-tarjeta p-5 space-y-4">
        <div className="flex items-start justify-between gap-3">
          <div>
            <h1 className="text-titulo text-texto">{nombre}</h1>
            {cliente.razonSocial && cliente.nombreCompleto && (
              <p className="text-apoyo text-texto-secundario">{cliente.razonSocial}</p>
            )}
          </div>
          <Button variant="texto" icono={Pencil} onClick={() => setEditando(true)}>
            Editar datos
          </Button>
        </div>

        {cliente.telefono && (
          <div className="grid grid-cols-2 gap-2">
            <Button variant="secundario" icono={Phone} href={`tel:${cliente.telefono.replace(/[^\d+]/g, '')}`}>
              Llamar
            </Button>
            <Button
              variant="secundario"
              icono={MessageCircle}
              href={enlaceWhatsApp(cliente.telefono, `Hola ${cliente.nombre || nombre}`)}
              target="_blank"
              rel="noopener noreferrer"
            >
              WhatsApp
            </Button>
          </div>
        )}

        <div className="flex items-end justify-between gap-3 border-t border-borde pt-4">
          <div>
            <p className="text-minimo uppercase tracking-wider text-texto-secundario">Debe en total</p>
            <p className="text-monto text-texto">{formatCurrency(deuda)}</p>
          </div>
          <Button icono={HandCoins} onClick={() => navigate(`/admin/prestamos?nuevo=true&cliente=${cliente.id}`)}>
            Nuevo préstamo
          </Button>
        </div>

        <dl className="grid grid-cols-3 gap-y-2 border-t border-borde pt-4 text-apoyo">
          <dt className="text-texto-secundario">Documento</dt>
          <dd className="col-span-2 text-texto">{cliente.documento}</dd>
          <dt className="text-texto-secundario">Email</dt>
          <dd className="col-span-2 text-texto break-all">{cliente.email || '-'}</dd>
          <dt className="text-texto-secundario">Teléfono</dt>
          <dd className="col-span-2 text-texto">{cliente.telefono || '-'}</dd>
          <dt className="text-texto-secundario">Portal</dt>
          <dd className="col-span-2 text-texto">
            {cliente.acceso && <StatusBadge status={cliente.acceso} />}
            {cliente.ultimoAcceso && (
              <span className="block text-minimo text-texto-secundario mt-1">
                Última vez: {formatDate(cliente.ultimoAcceso)}
              </span>
            )}
          </dd>
        </dl>
      </section>

      <section className="bg-superficie border border-borde rounded-tarjeta">
        <h2 className="text-seccion text-texto px-5 pt-4 pb-2">Préstamos ({prestamos.length})</h2>
        {prestamos.length === 0 ? (
          <p className="px-5 pb-4 text-apoyo text-texto-secundario">Todavía no tiene préstamos.</p>
        ) : (
          <ul className="divide-y divide-borde">
            {prestamos.map((p) => (
              <li key={p.id}>
                <button
                  type="button"
                  onClick={() => navigate(`/admin/prestamos/${p.id}`)}
                  className="flex w-full items-center justify-between gap-3 px-5 py-3 text-left hover:bg-fondo-suave focus-visible:outline focus-visible:outline-2 focus-visible:outline-foco"
                >
                  <span>
                    <span className="block text-cuerpo text-texto">Debe {formatCurrency(p.saldoRestante)}</span>
                    <span className="block text-apoyo text-texto-secundario">
                      Prestado {formatCurrency(p.monto)} · pagó {p.cuotasPagadas} de {p.totalCuotas}
                    </span>
                  </span>
                  <StatusBadge status={p.estado} />
                </button>
              </li>
            ))}
          </ul>
        )}
      </section>

      <InvitacionCliente cliente={cliente} />

      <Modal isOpen={editando} onClose={() => setEditando(false)} title="Editar cliente" variante="formulario">
        {editando && <ClienteForm inicial={cliente} onSubmit={guardar} loading={guardando} />}
      </Modal>
    </div>
  );
}

export default ClienteFichaPage;
