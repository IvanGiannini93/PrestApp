package com.prestapp.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Datos para registrar el pago de una cuota. El monto es siempre el de la cuota (no hay pagos parciales).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PagoRequest {

    /** Medio de pago: EFECTIVO, TRANSFERENCIA u OTRO. */
    @NotBlank(message = "El medio de pago es obligatorio")
    private String medioPago;
}
