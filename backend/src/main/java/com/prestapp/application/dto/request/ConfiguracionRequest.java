package com.prestapp.application.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Configuración del prestamista que edita su admin. Que cada mínimo no supere a su máximo lo valida el caso de uso.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConfiguracionRequest {

    @NotNull(message = "El monto mínimo es obligatorio")
    @Positive(message = "El monto mínimo tiene que ser positivo")
    private BigDecimal montoMinimo;

    @NotNull(message = "El monto máximo es obligatorio")
    @Positive(message = "El monto máximo tiene que ser positivo")
    private BigDecimal montoMaximo;

    @NotNull(message = "La tasa mínima es obligatoria")
    @Positive(message = "La tasa mínima tiene que ser positiva")
    private BigDecimal tasaMinima;

    @NotNull(message = "La tasa máxima es obligatoria")
    @Positive(message = "La tasa máxima tiene que ser positiva")
    private BigDecimal tasaMaxima;

    @NotNull(message = "El plazo mínimo es obligatorio")
    @Min(value = 1, message = "El plazo mínimo es de al menos 1 cuota")
    private Integer plazoMinimo;

    @NotNull(message = "El plazo máximo es obligatorio")
    @Min(value = 1, message = "El plazo máximo es de al menos 1 cuota")
    private Integer plazoMaximo;

    @NotNull(message = "Los días de gracia máximos son obligatorios")
    @Min(value = 0, message = "Los días de gracia máximos no pueden ser negativos")
    private Integer diasGraciaMaximo;

    @NotBlank(message = "La zona horaria es obligatoria")
    private String zonaHoraria;

    @NotBlank(message = "El nombre visible es obligatorio")
    @Size(max = 100, message = "El nombre visible no puede superar los 100 caracteres")
    private String nombreVisible;

    @NotBlank(message = "La firma de los mails es obligatoria")
    @Size(max = 100, message = "La firma no puede superar los 100 caracteres")
    private String firmaMails;
}
