package com.prestapp.domain.repository;

import com.prestapp.domain.model.Pago;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio de pagos de cuotas.
 */
public interface PagoRepository {

    /**
     * Guarda un pago.
     *
     * @param pago pago a guardar
     * @return pago guardado
     */
    Pago save(Pago pago);

    /**
     * Busca un pago por ID.
     *
     * @param id ID del pago
     * @return el pago, si existe
     */
    Optional<Pago> findById(Long id);

    /**
     * Devuelve el ID de la cuota de un pago, sin cargar entidades.
     *
     * @param pagoId ID del pago
     * @return ID de la cuota, si el pago existe
     */
    Optional<Long> findCuotaIdByPagoId(Long pagoId);

    /**
     * Lista los pagos (vigentes y anulados) de las cuotas de un préstamo, del más reciente al más antiguo.
     *
     * @param prestamoId ID del préstamo
     * @return pagos del préstamo
     */
    List<Pago> findByPrestamoId(Long prestamoId);

    /**
     * Pagos vigentes (no anulados) cobrados entre dos fechas, de préstamos en cualquier estado,
     * con la cuota y el préstamo cargados.
     *
     * @param desde primera fecha de cobro (inclusive)
     * @param hasta última fecha de cobro (inclusive)
     * @return pagos del período
     */
    List<Pago> findVigentesEntre(LocalDate desde, LocalDate hasta);
}
