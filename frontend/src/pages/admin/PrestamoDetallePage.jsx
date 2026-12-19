import { useCallback } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import PrestamoDetail from '../../components/admin/PrestamoDetail';
import Contenido from '../../components/common/Contenido';
import Esqueleto from '../../components/common/Esqueleto';
import { useAvisos } from '../../hooks/useAvisos';
import { useCarga } from '../../hooks/useCarga';
import { useVolver } from '../../hooks/useVolver';
import { registrarPago, anularPago } from '../../api/pagoApi';
import { cancelarPrestamo, getPrestamo } from '../../api/prestamoApi';
import { formatCurrency } from '../../utils/formatters';
import { mensajeDeError } from '../../utils/respuestas';

/**
 * Detalle de un préstamo con URL propia (`/admin/prestamos/:id`): se puede recargar, compartir y volver atrás.
 * Cobrar, anular un pago y cancelar el préstamo se hacen acá.
 */
function PrestamoDetallePage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const volver = useVolver('/admin/prestamos');
  const { avisar } = useAvisos();
  const cargar = useCallback(() => getPrestamo(id).then((res) => res.data.data), [id]);
  const { datos: prestamo, cargando, error, recargar } = useCarga(cargar, 'No se pudo cargar el préstamo');

  // Los errores de cobrar y anular los muestra el modal de PrestamoDetail: acá no se capturan.
  const handlePagar = async (cuotaId, medioPago) => {
    await registrarPago(cuotaId, medioPago);
    const cuota = prestamo.cuotas.find((c) => c.id === cuotaId);
    avisar(
      `Cobraste ${formatCurrency(cuota.monto)} de ${prestamo.clienteNombre} ${prestamo.clienteApellido}, cuota ${cuota.numeroCuota}`
    );
    recargar();
  };

  const handleAnular = async (pagoId, motivo) => {
    await anularPago(pagoId, motivo);
    avisar('Anulaste el pago: la cuota vuelve a quedar impaga');
    recargar();
  };

  const handleCancelar = async (prestamoId) => {
    try {
      await cancelarPrestamo(prestamoId);
      avisar('Cancelaste el préstamo');
      navigate('/admin/prestamos', { replace: true });
    } catch (err) {
      avisar(mensajeDeError(err, 'No se pudo cancelar el préstamo'), { tipo: 'error' });
    }
  };

  if (!prestamo) {
    return (
      <Contenido
        cargando={cargando}
        error={error}
        onReintentar={recargar}
        esqueleto={<Esqueleto filas={3} alto="h-32" />}
      />
    );
  }

  return (
    <PrestamoDetail
      prestamo={prestamo}
      onPagar={handlePagar}
      onAnular={handleAnular}
      onCancelar={handleCancelar}
      onBack={volver}
    />
  );
}

export default PrestamoDetallePage;
