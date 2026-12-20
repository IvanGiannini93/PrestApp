import { useState } from 'react';
import { Ban, Pencil, Plus, Search, Users } from 'lucide-react';
import Alerta from '../components/common/Alerta';
import Button from '../components/common/Button';
import Contenido from '../components/common/Contenido';
import Esqueleto from '../components/common/Esqueleto';
import EstadoVacio from '../components/common/EstadoVacio';
import Input from '../components/common/Input';
import MenuAcciones from '../components/common/MenuAcciones';
import Modal, { AccionesModal } from '../components/common/Modal';
import Pagination from '../components/common/Pagination';
import StatusBadge from '../components/common/StatusBadge';
import Table from '../components/common/Table';
import Tabs from '../components/common/Tabs';
import { useAvisos } from '../hooks/useAvisos';
import { colores, estados, coloresDeMarca } from '../theme/tokens';
import { ESTADOS_CONOCIDOS } from '../utils/estadoVisual';
import { fechaEnDias } from '../utils/formatters';

/** Componentes de la sección 3 del diagnóstico que todavía no existen, con el ticket que los trae. */
const PENDIENTES = [
  ['Pestaña y filtros en la URL; Pagination con «Cargar más»', '2.3'],
  ['Tarjeta de cuota (admin y cliente)', '3.1 y 3.4'],
];

/** Escala tipográfica: las clases van completas para que Tailwind las encuentre. */
const TIPOGRAFIA = [
  ['monto', 'text-monto'],
  ['titulo', 'text-titulo'],
  ['seccion', 'text-seccion'],
  ['cuerpo', 'text-cuerpo'],
  ['apoyo', 'text-apoyo'],
  ['minimo', 'text-minimo'],
];

const FILAS = [
  { id: 1, cliente: 'Ana Suárez', monto: '$ 17.700,00', estado: 'PENDIENTE' },
  { id: 2, cliente: 'Carlos Gómez', monto: '$ 125.000,00', estado: 'EN_MORA' },
  { id: 3, cliente: 'Lucía Martínez', monto: '$ 5.500,00', estado: 'PAGADA' },
];

/**
 * Sección de la página: título y contenido.
 * @param {Object} props
 * @param {string} props.titulo - Nombre del componente
 * @param {React.ReactNode} props.children - Ejemplos
 */
function Seccion({ titulo, children }) {
  return (
    <section className="bg-superficie border border-borde rounded-tarjeta p-6 space-y-4">
      <h2 className="text-seccion text-texto">{titulo}</h2>
      {children}
    </section>
  );
}

/**
 * Muestra de un color.
 * @param {Object} props
 * @param {string} props.nombre - Nombre del token
 * @param {string} props.valor - Color en hexadecimal
 */
function Muestra({ nombre, valor }) {
  return (
    <div className="flex items-center gap-2 text-minimo">
      <span className="h-8 w-8 rounded-campo border border-borde" style={{ backgroundColor: valor }} />
      <span>
        {nombre}
        <br />
        <span className="text-texto-secundario">{valor}</span>
      </span>
    </div>
  );
}

/**
 * Página interna (solo en desarrollo, `/ui`) con cada componente común, sus variantes y estados. Sirve para revisar
 * un cambio de diseño en un solo lugar antes de verlo pantalla por pantalla.
 */
function UiPage() {
  const { avisar } = useAvisos();
  const [modal, setModal] = useState(null);
  const [pestana, setPestana] = useState('ACTIVO');
  const [pagina, setPagina] = useState(0);
  const [monto, setMonto] = useState('125000');

  return (
    <main className="max-w-5xl mx-auto p-6 space-y-6">
      <h1 className="text-titulo text-texto">Componentes de PrestApp</h1>

      <Seccion titulo="Colores">
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
          {Object.entries(colores).map(([nombre, valor]) => (
            <Muestra key={nombre} nombre={nombre} valor={valor} />
          ))}
        </div>
        <h3 className="text-apoyo font-semibold text-texto">Estados</h3>
        <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
          {Object.entries(estados).map(([nombre, { texto, fondo }]) => (
            <div key={nombre} className="space-y-1">
              <Muestra nombre={`${nombre} (texto)`} valor={texto} />
              <Muestra nombre={`${nombre} (fondo)`} valor={fondo} />
            </div>
          ))}
        </div>
        <h3 className="text-apoyo font-semibold text-texto">Marcas elegibles</h3>
        <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
          {Object.entries(coloresDeMarca).map(([nombre, valor]) => (
            <Muestra key={nombre} nombre={nombre} valor={valor.marca} />
          ))}
        </div>
      </Seccion>

      <Seccion titulo="Tipografía">
        {TIPOGRAFIA.map(([nombre, clase]) => (
          <p key={nombre} className={`${clase} text-texto`}>
            {nombre}: $ 1.250.000,00
          </p>
        ))}
      </Seccion>

      <Seccion titulo="Button">
        <div className="flex flex-wrap gap-3">
          <Button variant="principal" icono={Plus}>
            Principal
          </Button>
          <Button variant="secundario">Secundario</Button>
          <Button variant="texto">Texto</Button>
          <Button variant="textoPeligro">Texto peligro</Button>
          <Button variant="peligro">Peligro</Button>
        </div>
        <div className="flex flex-wrap items-center gap-3">
          <Button size="sm">Chico</Button>
          <Button size="md">Mediano</Button>
          <Button size="lg">Grande</Button>
          <Button cargando>Guardando</Button>
          <Button disabled>Deshabilitado</Button>
        </div>
      </Seccion>

      <Seccion titulo="Input">
        <div className="grid sm:grid-cols-2 gap-4">
          <Input label="Texto" placeholder="Nombre" ayuda="Como figura en el documento" />
          <Input label="Con error" defaultValue="33555777" error="Ya existe un cliente con ese documento" />
          <Input label="Monto" type="monto" value={monto} onChange={(e) => setMonto(e.target.value)} />
          <Input label="Porcentaje" type="porcentaje" defaultValue="20" />
          <Input label="Fecha" type="date" defaultValue={fechaEnDias(30)} />
          <Input label="Selección" as="select" defaultValue="">
            <option value="">Elegí un cliente</option>
            <option value="1">Ana Suárez</option>
          </Input>
          <Input label="Contraseña" type="password" defaultValue="secreta" ayuda="Al menos 8 caracteres" />
          <Input label="Deshabilitado" defaultValue="No se puede editar" disabled />
        </div>
      </Seccion>

      <Seccion titulo="StatusBadge">
        <div className="flex flex-wrap gap-2">
          {ESTADOS_CONOCIDOS.map((estado) => (
            <StatusBadge key={estado} status={estado} />
          ))}
          <StatusBadge status="PENDIENTE" fechaVencimiento={fechaEnDias()} />
          <StatusBadge status="EN_MORA" fechaVencimiento={fechaEnDias(-10)} />
        </div>
      </Seccion>

      <Seccion titulo="Alerta">
        <Alerta tipo="info">Rige desde el próximo préstamo.</Alerta>
        <Alerta tipo="exito">Guardaste la configuración.</Alerta>
        <Alerta tipo="aviso">El cliente todavía no aceptó la invitación.</Alerta>
        <Alerta tipo="error">No se pudo cancelar el préstamo.</Alerta>
      </Seccion>

      <Seccion titulo="Aviso">
        <div className="flex flex-wrap gap-3">
          <Button variant="secundario" onClick={() => avisar('Cobraste $ 17.700,00 de Ana Suárez, cuota 1')}>
            Éxito
          </Button>
          <Button variant="secundario" onClick={() => avisar('No se pudo registrar el pago', { tipo: 'error' })}>
            Error
          </Button>
          <Button
            variant="secundario"
            onClick={() =>
              avisar('Creaste el préstamo de $ 30.000,00', {
                accion: { etiqueta: 'Ver préstamo', onClick: () => {} },
              })
            }
          >
            Con acción
          </Button>
        </div>
      </Seccion>

      <Seccion titulo="Modal">
        <div className="flex flex-wrap gap-3">
          <Button variant="secundario" onClick={() => setModal('confirmacion')}>
            Confirmación
          </Button>
          <Button variant="secundario" onClick={() => setModal('formulario')}>
            Formulario
          </Button>
        </div>
        <Modal
          isOpen={modal !== null}
          onClose={() => setModal(null)}
          title={modal === 'formulario' ? 'Nuevo cliente' : '¿Cancelar el préstamo?'}
          variante={modal || 'confirmacion'}
        >
          {modal === 'formulario' ? (
            <Input label="Nombre" />
          ) : (
            <p className="text-texto-secundario">Las cuotas pendientes dejan de cobrarse.</p>
          )}
          <AccionesModal>
            <Button variant="secundario" onClick={() => setModal(null)}>
              Volver
            </Button>
            <Button variant={modal === 'formulario' ? 'principal' : 'peligro'} onClick={() => setModal(null)}>
              {modal === 'formulario' ? 'Guardar' : 'Cancelar préstamo'}
            </Button>
          </AccionesModal>
        </Modal>
      </Seccion>

      <Seccion titulo="Tabs y Pagination">
        <Tabs
          tabs={[
            { key: 'ACTIVO', label: 'Activos' },
            { key: 'EN_MORA', label: 'En Mora' },
          ]}
          activeTab={pestana}
          onChange={setPestana}
          counters={{ ACTIVO: 6, EN_MORA: 1 }}
        />
        <Pagination currentPage={pagina} totalPages={5} onPageChange={setPagina} />
      </Seccion>

      <Seccion titulo="Table y menú de acciones">
        <Table
          columns={[
            { key: 'cliente', label: 'Cliente' },
            { key: 'monto', label: 'Monto' },
            { key: 'estado', label: 'Estado', tarjeta: 'esquina' },
          ]}
          data={FILAS}
          renderCell={(fila, key) => (key === 'estado' ? <StatusBadge status={fila.estado} /> : fila[key])}
          onRowClick={(fila) => avisar(`Abriste ${fila.cliente}`)}
          acciones={(fila) => (
            <MenuAcciones
              etiqueta={`Más acciones para ${fila.cliente}`}
              opciones={[
                { etiqueta: 'Editar', icono: Pencil, onClick: () => {} },
                { etiqueta: 'Cancelar préstamo', icono: Ban, peligro: true, onClick: () => {} },
              ]}
            />
          )}
        />
      </Seccion>

      <Seccion titulo="Carga, vacío y error">
        <div className="grid sm:grid-cols-2 gap-6">
          <Esqueleto filas={2} />
          <EstadoVacio
            icono={Users}
            titulo="Todavía no cargaste clientes"
            texto="Cargá a tus clientes para poder darles préstamos."
            accion={{ etiqueta: 'Nuevo Cliente', icono: Plus, onClick: () => {} }}
          />
          <EstadoVacio
            icono={Search}
            titulo="Ningún préstamo coincide con la búsqueda"
            texto="Probá con otro nombre o documento."
          />
          <Contenido cargando={false} error="Error al cargar préstamos" onReintentar={() => {}} />
        </div>
      </Seccion>

      <Seccion titulo="Pendientes">
        <ul className="list-disc pl-5 text-apoyo text-texto-secundario">
          {PENDIENTES.map(([nombre, ticket]) => (
            <li key={nombre}>
              {nombre}: ticket {ticket}
            </li>
          ))}
        </ul>
      </Seccion>
    </main>
  );
}

export default UiPage;
