package com.prestapp.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Pago de una cuota, vigente o anulado.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PagoResponse {

    /** ID del pago. */
    private Long id;

    /** ID de la cuota pagada. */
    private Long cuotaId;

    /** Número de la cuota dentro del préstamo. */
    private Integer numeroCuota;

    /** Monto cobrado. */
    private BigDecimal monto;

    /** Fecha del cobro. */
    private LocalDate fechaPago;

    /** Medio de pago. */
    private String medioPago;

    /** Usuario que registró el pago. */
    private String registradoPor;

    /** Momento en que se registró. */
    private LocalDateTime createdAt;

    /** Si el pago se anuló. */
    private boolean anulado;

    /** Motivo de la anulación. */
    private String motivoAnulacion;

    /** Usuario que anuló el pago. */
    private String anuladoPor;

    /** Momento de la anulación. */
    private LocalDateTime anuladoAt;
}
