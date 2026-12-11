package com.prestapp.application.config;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

/**
 * Reglas de negocio para dar un préstamo ({@code app.prestamos.*}). Los valores por defecto están en
 * {@code application.yml}; se pueden cambiar por variables de entorno sin tocar código.
 * Si un mínimo supera a su máximo, la aplicación no arranca.
 *
 * @param montoMinimo      capital mínimo
 * @param montoMaximo      capital máximo
 * @param tasaMinima       tasa de interés mínima, en porcentaje
 * @param tasaMaxima       tasa de interés máxima, en porcentaje
 * @param plazoMinimo      cantidad mínima de cuotas
 * @param plazoMaximo      cantidad máxima de cuotas
 * @param diasGraciaMaximo días de gracia máximos
 */
@Validated
@ConfigurationProperties(prefix = "app.prestamos")
public record ReglasPrestamo(
        @NotNull BigDecimal montoMinimo,
        @NotNull BigDecimal montoMaximo,
        @NotNull BigDecimal tasaMinima,
        @NotNull BigDecimal tasaMaxima,
        @NotNull Integer plazoMinimo,
        @NotNull Integer plazoMaximo,
        @NotNull Integer diasGraciaMaximo) {

    public ReglasPrestamo {
        exigirRango("monto", montoMinimo, montoMaximo);
        exigirRango("tasa", tasaMinima, tasaMaxima);
        if (plazoMinimo != null && plazoMaximo != null && (plazoMinimo < 1 || plazoMinimo > plazoMaximo)) {
            throw new IllegalArgumentException("app.prestamos: plazo-minimo debe ser >= 1 y <= plazo-maximo");
        }
        if (diasGraciaMaximo != null && diasGraciaMaximo < 0) {
            throw new IllegalArgumentException("app.prestamos: dias-gracia-maximo no puede ser negativo");
        }
    }

    private static void exigirRango(String nombre, BigDecimal minimo, BigDecimal maximo) {
        if (minimo != null && maximo != null && (minimo.signum() <= 0 || minimo.compareTo(maximo) > 0)) {
            throw new IllegalArgumentException(
                    "app.prestamos: " + nombre + "-minimo debe ser positivo y <= " + nombre + "-maximo");
        }
    }
}
