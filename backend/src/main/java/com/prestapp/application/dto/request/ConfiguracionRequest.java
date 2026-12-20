package com.prestapp.application.dto.request;

import com.prestapp.domain.model.enums.ColorMarca;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Configuración del prestamista que edita su admin. Los topes coinciden con las columnas (V23). Que cada mínimo no
 * supere a su máximo lo valida el caso de uso.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConfiguracionRequest {

    /** Tope del plazo (cuotas): más que suficiente para cuotas diarias de 10 años. */
    public static final int MAXIMO_CUOTAS = 3650;

    /** Tope de los días de gracia. */
    public static final int MAXIMO_DIAS_GRACIA = 365;

    @NotNull(message = "El monto mínimo es obligatorio")
    @Positive(message = "El monto mínimo tiene que ser positivo")
    @Digits(integer = 10, fraction = 2, message = "El monto mínimo admite hasta 10 dígitos enteros y 2 decimales")
    private BigDecimal montoMinimo;

    @NotNull(message = "El monto máximo es obligatorio")
    @Positive(message = "El monto máximo tiene que ser positivo")
    @Digits(integer = 10, fraction = 2, message = "El monto máximo admite hasta 10 dígitos enteros y 2 decimales")
    private BigDecimal montoMaximo;

    @NotNull(message = "La tasa mínima es obligatoria")
    @Positive(message = "La tasa mínima tiene que ser positiva")
    @Digits(integer = 3, fraction = 2, message = "La tasa mínima admite hasta 3 dígitos enteros y 2 decimales")
    private BigDecimal tasaMinima;

    @NotNull(message = "La tasa máxima es obligatoria")
    @Positive(message = "La tasa máxima tiene que ser positiva")
    @Digits(integer = 3, fraction = 2, message = "La tasa máxima admite hasta 3 dígitos enteros y 2 decimales")
    private BigDecimal tasaMaxima;

    @NotNull(message = "El plazo mínimo es obligatorio")
    @Min(value = 1, message = "El plazo mínimo es de al menos 1 cuota")
    @Max(value = MAXIMO_CUOTAS, message = "El plazo mínimo no puede superar las " + MAXIMO_CUOTAS + " cuotas")
    private Integer plazoMinimo;

    @NotNull(message = "El plazo máximo es obligatorio")
    @Min(value = 1, message = "El plazo máximo es de al menos 1 cuota")
    @Max(value = MAXIMO_CUOTAS, message = "El plazo máximo no puede superar las " + MAXIMO_CUOTAS + " cuotas")
    private Integer plazoMaximo;

    @NotNull(message = "Los días de gracia máximos son obligatorios")
    @Min(value = 0, message = "Los días de gracia máximos no pueden ser negativos")
    @Max(value = MAXIMO_DIAS_GRACIA, message = "Los días de gracia máximos no pueden superar " + MAXIMO_DIAS_GRACIA)
    private Integer diasGraciaMaximo;

    @NotBlank(message = "La zona horaria es obligatoria")
    private String zonaHoraria;

    @NotBlank(message = "El nombre visible es obligatorio")
    @Size(max = 100, message = "El nombre visible no puede superar los 100 caracteres")
    @Pattern(regexp = "[^\\r\\n]*", message = "El nombre visible no puede tener saltos de línea")
    private String nombreVisible;

    @NotBlank(message = "La firma de los mails es obligatoria")
    @Size(max = 100, message = "La firma no puede superar los 100 caracteres")
    private String firmaMails;

    /** Color de marca; sin él, queda el que tenía (los clientes de antes no lo mandan). */
    private ColorMarca colorMarca;

    /** Teléfono de contacto para los clientes; {@code null}: queda el que tenía; vacío: se borra. */
    @Size(max = 30, message = "El teléfono no puede superar los 30 caracteres")
    @Pattern(regexp = "[0-9+()\\- ]*", message = "El teléfono solo puede tener números, espacios, +, - y paréntesis")
    private String telefonoContacto;

    /** Alias o CBU/CVU para que le transfieran; {@code null}: queda el que tenía; vacío: se borra. */
    @Size(max = 100, message = "El alias no puede superar los 100 caracteres")
    @Pattern(regexp = "[^\\r\\n]*", message = "El alias no puede tener saltos de línea")
    private String aliasPago;
}
