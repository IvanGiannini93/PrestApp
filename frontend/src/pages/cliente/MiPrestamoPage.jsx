import { Banknote } from 'lucide-react';
import { useAuth } from '../../hooks/useAuth';
import { useCarga } from '../../hooks/useCarga';
import ProximaCuota from '../../components/cliente/ProximaCuota';
import ResumenPrestamo from '../../components/cliente/ResumenPrestamo';
import Contenido from '../../components/common/Contenido';
import Esqueleto from '../../components/common/Esqueleto';
import EstadoVacio from '../../components/common/EstadoVacio';
import { getMiPrestamo, getMiPrestamoDetalle } from '../../api/portalApi';

/**
 * Préstamos vigentes del cliente, cada uno con sus cuotas ordenadas por número.
 * @returns {Promise<Array>} Préstamos con `cuotas`
 */
const cargarMisPrestamos = async () => {
  const lista = (await getMiPrestamo()).data.data || [];
  const detalles = await Promise.all(lista.map((p) => getMiPrestamoDetalle(p.id).then((res) => res.data.data)));
  return detalles.map((p) => ({ ...p, cuotas: [...(p.cuotas || [])].sort((a, b) => a.numeroCuota - b.numeroCuota) }));
};

/**
 * La cuota que va arriba, entre todos los préstamos: la atrasada más vieja o, si no hay, la que vence primero.
 * @param {Array} prestamos - Préstamos con cuotas
 * @returns {{ cuota: Object, prestamo: Object }|null} Cuota y su préstamo
 */
function cuotaDestacada(prestamos) {
  const impagas = prestamos.flatMap((prestamo) =>
    prestamo.cuotas.filter((c) => c.estado !== 'PAGADA').map((cuota) => ({ cuota, prestamo }))
  );
  // Las fechas yyyy-MM-dd se ordenan bien como texto.
  const porFecha = (a, b) => a.cuota.fechaVencimiento.localeCompare(b.cuota.fechaVencimiento);
  const atrasadas = impagas.filter((x) => x.cuota.estado === 'EN_MORA').sort(porFecha);
  return atrasadas[0] || impagas.sort(porFecha)[0] || null;
}

/**
 * Inicio del cliente: cuánto paga y cuándo, cuánto le falta y las cuotas que vienen. Con varios préstamos, arriba
 * la cuota más próxima de todos y abajo una tarjeta por préstamo.
 */
function MiPrestamoPage() {
  const { user } = useAuth();
  const {
    datos: prestamos,
    cargando,
    error,
    recargar,
  } = useCarga(cargarMisPrestamos, 'No se pudieron cargar tus préstamos');
  const destacada = prestamos ? cuotaDestacada(prestamos) : null;
  const varios = prestamos?.length > 1;

  return (
    <div className="max-w-xl space-y-4">
      <h1 className="text-titulo text-texto">Hola, {user?.displayName || user?.username}</h1>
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
        <div className="space-y-4">
          {destacada && <ProximaCuota cuota={destacada.cuota} totalCuotas={destacada.prestamo.totalCuotas} />}
          {prestamos?.map((prestamo, i) => (
            <ResumenPrestamo
              key={prestamo.id}
              prestamo={prestamo}
              omitirCuotaId={destacada?.cuota.id}
              titulo={varios ? `Préstamo ${i + 1}` : undefined}
            />
          ))}
        </div>
      </Contenido>
    </div>
  );
}

export default MiPrestamoPage;
