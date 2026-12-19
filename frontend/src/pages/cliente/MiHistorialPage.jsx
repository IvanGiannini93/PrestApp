import { useCallback, useState } from 'react';
import { ReceiptText } from 'lucide-react';
import { useCarga } from '../../hooks/useCarga';
import Contenido from '../../components/common/Contenido';
import EstadoVacio from '../../components/common/EstadoVacio';
import HistorialPrestamos from '../../components/cliente/HistorialPrestamos';
import Tabs from '../../components/common/Tabs';
import { getMiHistorial, getMiPrestamo } from '../../api/portalApi';

const TABS = [
  { key: 'activos', label: 'Activos', cargar: getMiPrestamo, vacio: 'No tenés préstamos activos' },
  {
    key: 'completados',
    label: 'Completados',
    cargar: () => getMiHistorial('COMPLETADO'),
    vacio: 'Todavía no terminaste de pagar ningún préstamo',
  },
  {
    key: 'cancelados',
    label: 'Cancelados',
    cargar: () => getMiHistorial('CANCELADO'),
    vacio: 'No tenés préstamos cancelados',
  },
];

/**
 * Página de historial de préstamos del cliente con tabs.
 */
function MiHistorialPage() {
  const [activeTab, setActiveTab] = useState('activos');
  const pestana = TABS.find((t) => t.key === activeTab);
  const cargar = useCallback(() => pestana.cargar().then((res) => res.data.data || []), [pestana]);
  const { datos: prestamos, cargando, error, recargar } = useCarga(cargar, 'No se pudieron cargar tus préstamos');

  return (
    <div>
      <h2 className="text-2xl font-bold text-texto mb-4">Mis Préstamos</h2>
      <div className="mb-4">
        <Tabs tabs={TABS} activeTab={activeTab} onChange={setActiveTab} />
      </div>
      <Contenido
        cargando={cargando}
        error={error}
        onReintentar={recargar}
        vacio={prestamos?.length === 0}
        estadoVacio={<EstadoVacio icono={ReceiptText} titulo={pestana.vacio} />}
      >
        <HistorialPrestamos prestamos={prestamos} showStatus={true} />
      </Contenido>
    </div>
  );
}

export default MiHistorialPage;
