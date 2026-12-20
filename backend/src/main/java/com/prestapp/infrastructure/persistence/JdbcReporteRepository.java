package com.prestapp.infrastructure.persistence;

import com.prestapp.domain.model.enums.EstadoPrestamo;
import com.prestapp.domain.repository.ReporteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * {@link ReporteRepository} con SQL de Postgres: la agregación la hace la base y vuelve una fila por grupo.
 * <p>
 * Todas las consultas filtran por prestamista en cada tabla que leen ({@code prestamista_id = :prestamistaId}),
 * además de Row Level Security: el SQL propio no pasa por el filtro de Hibernate.
 * </p>
 */
@Repository
@RequiredArgsConstructor
public class JdbcReporteRepository implements ReporteRepository {

    private final NamedParameterJdbcTemplate jdbc;

    /**
     * {@inheritDoc}
     */
    @Override
    public ResumenCobranza resumenCobranza(long prestamistaId, LocalDate hoy) {
        Map<String, TotalCuotas> totales = new HashMap<>();
        BigDecimal[] parciales = {BigDecimal.ZERO};
        jdbc.query("""
                SELECT CASE WHEN c.estado = 'PAGADA' THEN 'PAGADAS'
                            WHEN c.fecha_vencimiento < :hoy THEN 'VENCIDAS'
                            ELSE 'PENDIENTES' END AS categoria,
                       COUNT(*) AS cantidad,
                       SUM(CASE WHEN c.estado = 'PAGADA' THEN c.monto ELSE c.monto - c.monto_pagado END) AS monto,
                       SUM(CASE WHEN c.estado = 'PAGADA' THEN 0 ELSE c.monto_pagado END) AS parcial
                FROM cuotas c
                JOIN prestamos p ON p.id = c.prestamo_id
                WHERE c.prestamista_id = :prestamistaId AND p.prestamista_id = :prestamistaId
                  AND p.estado IN ('ACTIVO', 'EN_MORA')
                GROUP BY categoria
                """, new MapSqlParameterSource("hoy", hoy).addValue("prestamistaId", prestamistaId),
                rs -> {
                    totales.put(rs.getString("categoria"),
                            new TotalCuotas(rs.getLong("cantidad"), rs.getBigDecimal("monto")));
                    parciales[0] = parciales[0].add(rs.getBigDecimal("parcial"));
                });
        // Lo pagado de cuotas a medias suma al monto cobrado (no a la cantidad de cuotas pagadas): así
        // pagadas + vencidas + pendientes sigue siendo el total de la cartera.
        TotalCuotas pagadas = totales.getOrDefault("PAGADAS", TotalCuotas.VACIO);
        return new ResumenCobranza(
                new TotalCuotas(pagadas.cantidad(), pagadas.monto().add(parciales[0])),
                totales.getOrDefault("VENCIDAS", TotalCuotas.VACIO),
                totales.getOrDefault("PENDIENTES", TotalCuotas.VACIO));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<EstadoPrestamo, Long> prestamosPorEstado(long prestamistaId) {
        Map<EstadoPrestamo, Long> contadores = new EnumMap<>(EstadoPrestamo.class);
        jdbc.query("SELECT estado, COUNT(*) AS cantidad FROM prestamos"
                        + " WHERE prestamista_id = :prestamistaId GROUP BY estado",
                new MapSqlParameterSource("prestamistaId", prestamistaId),
                rs -> {
                    contadores.put(EstadoPrestamo.valueOf(rs.getString("estado")), rs.getLong("cantidad"));
                });
        return contadores;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<Integer, BigDecimal> cobradoPorSemana(long prestamistaId, LocalDate desde, LocalDate hasta) {
        return montoPorSemana("""
                SELECT (pg.fecha_pago - CAST(:desde AS DATE)) / 7 AS semana, SUM(pg.monto) AS monto
                FROM pagos pg
                WHERE pg.prestamista_id = :prestamistaId
                  AND pg.anulado = FALSE AND pg.fecha_pago BETWEEN :desde AND :hasta
                GROUP BY semana
                """, prestamistaId, desde, hasta);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<Integer, BigDecimal> esperadoPorSemana(long prestamistaId, LocalDate desde, LocalDate hasta) {
        return montoPorSemana("""
                SELECT (c.fecha_vencimiento - CAST(:desde AS DATE)) / 7 AS semana, SUM(c.monto) AS monto
                FROM cuotas c
                WHERE c.prestamista_id = :prestamistaId
                  AND c.estado <> 'CANCELADA' AND c.fecha_vencimiento BETWEEN :desde AND :hasta
                GROUP BY semana
                """, prestamistaId, desde, hasta);
    }

    /**
     * {@inheritDoc}
     * <p>
     * Neto de cada pago = monto × tasa / (100 + tasa), con la proporción redondeada a 10 decimales y el
     * resultado a 2 (mitad hacia arriba), igual que se calculaba en Java.
     */
    @Override
    public Map<LocalDate, IngresoMensual> ingresosPorMes(long prestamistaId, LocalDate desde, LocalDate hasta) {
        Map<LocalDate, IngresoMensual> ingresos = new HashMap<>();
        jdbc.query("""
                SELECT CAST(DATE_TRUNC('month', pg.fecha_pago) AS DATE) AS mes,
                       SUM(pg.monto) AS bruto,
                       SUM(ROUND(pg.monto * ROUND(p.tasa_interes / (p.tasa_interes + 100), 10), 2)) AS neto
                FROM pagos pg
                JOIN cuotas c ON c.id = pg.cuota_id
                JOIN prestamos p ON p.id = c.prestamo_id
                WHERE pg.prestamista_id = :prestamistaId AND c.prestamista_id = :prestamistaId
                  AND p.prestamista_id = :prestamistaId
                  AND pg.anulado = FALSE AND pg.fecha_pago BETWEEN :desde AND :hasta
                GROUP BY mes
                """, rango(prestamistaId, desde, hasta),
                rs -> {
                    ingresos.put(rs.getObject("mes", LocalDate.class),
                            new IngresoMensual(rs.getBigDecimal("bruto"), rs.getBigDecimal("neto")));
                });
        return ingresos;
    }

    private Map<Integer, BigDecimal> montoPorSemana(String sql, long prestamistaId, LocalDate desde, LocalDate hasta) {
        Map<Integer, BigDecimal> montos = new HashMap<>();
        jdbc.query(sql, rango(prestamistaId, desde, hasta),
                rs -> {
                    montos.put(rs.getInt("semana"), rs.getBigDecimal("monto"));
                });
        return montos;
    }

    private static MapSqlParameterSource rango(long prestamistaId, LocalDate desde, LocalDate hasta) {
        return new MapSqlParameterSource().addValue("prestamistaId", prestamistaId)
                .addValue("desde", desde).addValue("hasta", hasta);
    }
}
