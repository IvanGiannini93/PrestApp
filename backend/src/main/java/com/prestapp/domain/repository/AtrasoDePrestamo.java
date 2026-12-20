package com.prestapp.domain.repository;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Resumen del atraso de un préstamo: sus cuotas en mora agrupadas.
 *
 * @param prestamoId          préstamo
 * @param vencimientoMasViejo vencimiento de la cuota en mora más vieja
 * @param cuotas              cuántas cuotas tiene en mora
 * @param total               suma de esas cuotas
 */
public record AtrasoDePrestamo(Long prestamoId, LocalDate vencimientoMasViejo, Long cuotas, BigDecimal total) {
}
