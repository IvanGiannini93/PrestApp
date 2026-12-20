package com.prestapp.application.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Datos para registrar el pago de una cuota: medio, y opcionalmente monto (un pago parcial) y fecha real del cobro.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PagoRequest {

    /** Medio de pago: EFECTIVO, TRANSFERENCIA u OTRO. */
    @NotBlank(message = "El medio de pago es obligatorio")
    private String medioPago;

    /** Monto cobrado; sin él, lo que falta de la cuota. Nunca más que eso (no hay excedentes). */
    @DecimalMin(value = "0.01", message = "El monto tiene que ser mayor que cero")
    @Digits(integer = 10, fraction = 2, message = "El monto admite hasta 2 decimales")
    private BigDecimal monto;

    /** Fecha real del cobro; sin ella, hoy. Entre hoy y {@code PagoUseCase.DIAS_HACIA_ATRAS} días atrás. */
    private LocalDate fecha;
}
