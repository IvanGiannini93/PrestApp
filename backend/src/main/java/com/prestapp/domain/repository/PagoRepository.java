package com.prestapp.domain.repository;

import com.prestapp.domain.model.Pago;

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
     * Pagos de todos los préstamos de un cliente, vigentes y anulados.
     *
     * @param clienteId cliente
     * @return sus pagos, del cobro más reciente al más viejo (con cuota y préstamo cargados)
     */
    List<Pago> findByClienteId(Long clienteId);

}
