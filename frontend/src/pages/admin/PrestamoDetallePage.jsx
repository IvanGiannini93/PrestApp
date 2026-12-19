import { useCallback } from 'react';
import { useParams } from 'react-router-dom';
import PrestamoDetail from '../../components/admin/PrestamoDetail';
import Contenido from '../../components/common/Contenido';
import Esqueleto from '../../components/common/Esqueleto';
import { useAvisos } from '../../hooks/useAvisos';
import { useCarga } from '../../hooks/useCarga';
import { useVolver } from '../../hooks/useVolver';
import { anularPago } from '../../api/pagoApi';
import { cancelarPrestamo, getPrestamo } from '../../api/prestamoApi';
import { getCliente } from '../../api/clienteApi';
import { mensajeDeError } from '../../utils/respuestas';

/**
 * Detalle de un préstamo con URL propia (`/admin/prestamos/:id`): se puede recargar, compartir y volver atrás.
 * Cobrar, anular un pago y cancelar el préstamo se hacen acá.
 */
function PrestamoDetallePage() {
  const { id } = useParams();
  const volver = useVolver('/admin/prestamos');
  const { avisar } = useAvisos();
  // El cliente trae el comercio y el teléfono, que el préstamo no tiene.
  const cargar = useCallback(async () => {
    const prestamo = (await getPrestamo(id)).data.data;
    // Sin el cliente el detalle se muestra igual, sin comercio ni contacto.
    const cliente = await getCliente(prestamo.clienteId)
      .then((res) => res.data.data)
      .catch(() => null);
    return { ...prestamo, cliente };
  }, [id]);
  const { datos: prestamo, cargando, error, recargar } = useCarga(cargar, 'No se pudo cargar el préstamo');

  // Los errores de anular los muestra el modal de PrestamoDetail: acá no se capturan.
  const handleAnular = async (pagoId, motivo) => {
    await anularPago(pagoId, motivo);
    avisar('Anulaste el pago: la cuota vuelve a quedar impaga');
    recargar();
  };

  const handleCancelar = async (prestamoId) => {
    try {
      await cancelarPrestamo(prestamoId);
      avisar('Cancelaste el préstamo');
      volver();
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
      onCobrado={recargar}
      onAnular={handleAnular}
      onCancelar={handleCancelar}
      onBack={volver}
    />
  );
}

export default PrestamoDetallePage;
