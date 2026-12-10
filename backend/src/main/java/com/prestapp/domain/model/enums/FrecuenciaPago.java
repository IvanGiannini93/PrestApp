package com.prestapp.domain.model.enums;

import java.time.LocalDate;

/**
 * Frecuencia de pago de un préstamo.
 * <p>
 * Define el intervalo entre cuotas consecutivas.
 * </p>
 */
public enum FrecuenciaPago {

    /** Pago cada día. */
    DIARIA(1),

    /** Pago cada 7 días. */
    SEMANAL(7),

    /** Pago cada 14 días. */
    QUINCENAL(14),

    /** Pago el mismo día de cada mes (mes calendario; el último día si el mes es más corto). */
    MENSUAL(30);

    private final int diasEntreCuotas;

    FrecuenciaPago(int diasEntreCuotas) {
        this.diasEntreCuotas = diasEntreCuotas;
    }

    /**
     * Obtiene la cantidad de días entre cuotas. Para MENSUAL es una aproximación (30):
     * las fechas se calculan con {@link #fechaCuota(LocalDate, int)}.
     *
     * @return número de días entre cuotas consecutivas
     */
    public int getDiasEntreCuotas() {
        return diasEntreCuotas;
    }

    /**
     * Fecha de cobro de la cuota {@code numeroCuota} (1 = primer cobro).
     * <p>
     * MENSUAL usa meses calendario contados desde el primer cobro (no desde la cuota anterior):
     * un primer cobro el 31/01 da 28/02 (o 29/02), 31/03, 30/04. Las demás frecuencias suman días fijos.
     * </p>
     *
     * @param primerCobro fecha del primer cobro
     * @param numeroCuota número de cuota, desde 1
     * @return fecha de cobro de esa cuota
     */
    public LocalDate fechaCuota(LocalDate primerCobro, int numeroCuota) {
        int cuotasDespuesDeLaPrimera = numeroCuota - 1;
        if (this == MENSUAL) {
            return primerCobro.plusMonths(cuotasDespuesDeLaPrimera);
        }
        return primerCobro.plusDays((long) diasEntreCuotas * cuotasDespuesDeLaPrimera);
    }
}
