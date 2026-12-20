package com.prestapp.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Un pago, como lo ve el cliente: sin los usuarios que lo registraron o anularon.
 *
 * @param id              número del pago (el del comprobante)
 * @param prestamoId      préstamo
 * @param numeroCuota     cuota pagada
 * @param totalCuotas     cuotas del préstamo
 * @param monto           monto cobrado
 * @param fechaPago       fecha del cobro
 * @param medioPago       medio (EFECTIVO, TRANSFERENCIA, ...)
 * @param anulado         si se anuló
 * @param motivoAnulacion por qué se anuló ({@code null} si no)
 */
public record PagoClienteResponse(Long id, Long prestamoId, Integer numeroCuota, Integer totalCuotas, BigDecimal monto,
                                  LocalDate fechaPago, String medioPago, boolean anulado, String motivoAnulacion) {
}
