package com.prestapp.application.dto.request;

import com.prestapp.application.validation.ReglasPrestamoValidas;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO de solicitud para creación de préstamos.
 * <p>
 * Contiene los parámetros necesarios para crear un préstamo
 * Los rangos (monto, tasa, plazo, días de gracia), la fecha mínima y lo ya cobrado de un préstamo en curso los valida
 * {@link ReglasPrestamoValidas} contra la configuración del prestamista.
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ReglasPrestamoValidas
public class PrestamoRequest {

    /** ID del cliente al que se otorga el préstamo. */
    @NotNull(message = "El ID del cliente es obligatorio")
    private Long clienteId;

    /** Monto del capital (entre 1,000 y 10,000,000). */
    @NotNull(message = "El monto es obligatorio")
    private BigDecimal monto;

    /** Tasa de interés anual (entre 0.1% y 100%). */
    @NotNull(message = "La tasa de interés es obligatoria")
    private BigDecimal tasaInteres;

    /** Plazo: número de cuotas (entre 1 y 365). */
    @NotNull(message = "El plazo es obligatorio")
    private Integer plazo;

    /** Frecuencia de pago: DIARIA, SEMANAL, QUINCENAL o MENSUAL. */
    @NotBlank(message = "La frecuencia de pago es obligatoria")
    @Pattern(regexp = "DIARIA|SEMANAL|QUINCENAL|MENSUAL", message = "La frecuencia debe ser DIARIA, SEMANAL, QUINCENAL o MENSUAL")
    private String frecuencia;

    /** Fecha del primer cobro del préstamo. */
    @NotNull(message = "La fecha de primer cobro es obligatoria")
    private LocalDate fechaInicio;

    /** Días de gracia después de la fecha de cobro (0 = sin gracia, máximo 30). */
    @Min(value = 0, message = "Los días de gracia no pueden ser negativos")
    private Integer diasGracia;

    /**
     * Préstamo en curso: ya se venía cobrando antes de cargarlo en la app (ej. anotado en un cuaderno). Admite un
     * primer cobro pasado y lo ya cobrado ({@link #cuotasCobradas}, {@link #pagoParcial}).
     */
    private Boolean enCurso;

    /** Préstamo en curso: cuántas cuotas, desde la primera, ya se cobraron enteras. */
    @Min(value = 0, message = "Las cuotas cobradas no pueden ser negativas")
    private Integer cuotasCobradas;

    /** Préstamo en curso: lo que ya se cobró de la cuota siguiente a las cobradas (opcional). */
    @Positive(message = "El pago parcial tiene que ser mayor que cero")
    private BigDecimal pagoParcial;

    /** Si es un préstamo en curso. */
    public boolean esEnCurso() {
        return Boolean.TRUE.equals(enCurso);
    }
}
