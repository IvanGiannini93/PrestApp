package com.prestapp.domain.repository;

import com.prestapp.domain.model.enums.EstadoPrestamo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * Consultas agregadas de los reportes: se calculan en la base (SUM / COUNT ... GROUP BY), sin traer filas.
 */
public interface ReporteRepository {

    /** Cantidad y monto de un grupo de cuotas. */
    record TotalCuotas(long cantidad, BigDecimal monto) {
        public static final TotalCuotas VACIO = new TotalCuotas(0, BigDecimal.ZERO);
    }

    /** Cuotas de los préstamos vigentes (activos o en mora), separadas según la fecha de referencia. */
    record ResumenCobranza(TotalCuotas pagadas, TotalCuotas vencidas, TotalCuotas pendientes) {
    }

    /** Ingresos de un mes: bruto (lo cobrado) y neto (la parte de interés de cada pago, redondeada pago por pago). */
    record IngresoMensual(BigDecimal bruto, BigDecimal neto) {
        public static final IngresoMensual VACIO = new IngresoMensual(BigDecimal.ZERO, BigDecimal.ZERO);
    }

    /**
     * @param hoy fecha de referencia: impaga con vencimiento anterior = vencida; desde hoy = pendiente
     * @return resumen de cobranza
     */
    ResumenCobranza resumenCobranza(LocalDate hoy);

    /**
     * @return cantidad de préstamos por estado (los estados sin préstamos no aparecen)
     */
    Map<EstadoPrestamo, Long> prestamosPorEstado();

    /**
     * Pagos vigentes por semana, contando semanas de 7 días desde {@code desde}.
     *
     * @return número de semana (0 = la que empieza en {@code desde}) → monto cobrado
     */
    Map<Integer, BigDecimal> cobradoPorSemana(LocalDate desde, LocalDate hasta);

    /**
     * Cuotas no canceladas por semana de vencimiento, contando semanas de 7 días desde {@code desde}.
     *
     * @return número de semana → monto que vence
     */
    Map<Integer, BigDecimal> esperadoPorSemana(LocalDate desde, LocalDate hasta);

    /**
     * Pagos vigentes por mes, de préstamos en cualquier estado.
     *
     * @return primer día del mes → ingresos del mes
     */
    Map<LocalDate, IngresoMensual> ingresosPorMes(LocalDate desde, LocalDate hasta);
}
