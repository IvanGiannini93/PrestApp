import { useState } from 'react';
import { Banknote } from 'lucide-react';
import { useAuth } from '../../hooks/useAuth';
import { useCarga } from '../../hooks/useCarga';
import PrestamoActivo from '../../components/cliente/PrestamoActivo';
import Contenido from '../../components/common/Contenido';
import Esqueleto from '../../components/common/Esqueleto';
import EstadoVacio from '../../components/common/EstadoVacio';
import { getMiPrestamo } from '../../api/portalApi';

const cargarMisPrestamos = () => getMiPrestamo().then((res) => res.data.data || []);

/**
 * Página del préstamo activo del cliente.
 */
function MiPrestamoPage() {
  const { user } = useAuth();
  const {
    datos: prestamos,
    cargando,
    error,
    recargar,
  } = useCarga(cargarMisPrestamos, 'No se pudieron cargar tus préstamos');
  const [expandedId, setExpandedId] = useState(null);

  const hoy = new Date();
  const opcionesFecha = { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' };
  const fechaFormateada = hoy.toLocaleDateString('es-AR', opcionesFecha);

  const handleToggle = (prestamo) => setExpandedId(expandedId === prestamo.id ? null : prestamo.id);

  return (
    <div>
      {/* Header con saludo */}
      <div className="bg-gradient-to-r from-primary-700 to-primary-600 rounded-xl p-6 mb-6 text-white">
        <h2 className="text-xl font-bold">Hola, {user?.displayName || user?.username}</h2>
        <p className="text-primary-200 text-sm mt-1 capitalize">{fechaFormateada}</p>
      </div>

      <h3 className="text-lg font-semibold text-texto mb-4">Mis Préstamos</h3>
      <Contenido
        cargando={cargando}
        error={error}
        onReintentar={recargar}
        vacio={prestamos?.length === 0}
        estadoVacio={
          <EstadoVacio
            icono={Banknote}
            titulo="No tenés préstamos vigentes"
            texto="Cuando tu prestamista te otorgue uno, lo vas a ver acá con sus cuotas."
          />
        }
        esqueleto={<Esqueleto filas={2} alto="h-40" />}
      >
        <PrestamoActivo prestamos={prestamos} onSelect={handleToggle} expandedId={expandedId} />
      </Contenido>
    </div>
  );
}

export default MiPrestamoPage;
