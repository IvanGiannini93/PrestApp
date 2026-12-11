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
 */
@Repository
@RequiredArgsConstructor
public class JdbcReporteRepository implements ReporteRepository {

    private final NamedParameterJdbcTemplate jdbc;

    /**
     * {@inheritDoc}
     */
    @Override
    public ResumenCobranza resumenCobranza(LocalDate hoy) {
        Map<String, TotalCuotas> totales = new HashMap<>();
        jdbc.query("""
                SELECT CASE WHEN c.estado = 'PAGADA' THEN 'PAGADAS'
                            WHEN c.fecha_vencimiento < :hoy THEN 'VENCIDAS'
                            ELSE 'PENDIENTES' END AS categoria,
                       COUNT(*) AS cantidad,
                       SUM(c.monto) AS monto
                FROM cuotas c
                JOIN prestamos p ON p.id = c.prestamo_id
                WHERE p.estado IN ('ACTIVO', 'EN_MORA')
                GROUP BY categoria
                """, new MapSqlParameterSource("hoy", hoy),
                rs -> {
                    totales.put(rs.getString("categoria"),
                            new TotalCuotas(rs.getLong("cantidad"), rs.getBigDecimal("monto")));
                });
        return new ResumenCobranza(
                totales.getOrDefault("PAGADAS", TotalCuotas.VACIO),
                totales.getOrDefault("VENCIDAS", TotalCuotas.VACIO),
                totales.getOrDefault("PENDIENTES", TotalCuotas.VACIO));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<EstadoPrestamo, Long> prestamosPorEstado() {
        Map<EstadoPrestamo, Long> contadores = new EnumMap<>(EstadoPrestamo.class);
        jdbc.query("SELECT estado, COUNT(*) AS cantidad FROM prestamos GROUP BY estado",
                rs -> {
                    contadores.put(EstadoPrestamo.valueOf(rs.getString("estado")), rs.getLong("cantidad"));
                });
        return contadores;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<Integer, BigDecimal> cobradoPorSemana(LocalDate desde, LocalDate hasta) {
        return montoPorSemana("""
                SELECT (pg.fecha_pago - CAST(:desde AS DATE)) / 7 AS semana, SUM(pg.monto) AS monto
                FROM pagos pg
                WHERE pg.anulado = FALSE AND pg.fecha_pago BETWEEN :desde AND :hasta
                GROUP BY semana
                """, desde, hasta);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<Integer, BigDecimal> esperadoPorSemana(LocalDate desde, LocalDate hasta) {
        return montoPorSemana("""
                SELECT (c.fecha_vencimiento - CAST(:desde AS DATE)) / 7 AS semana, SUM(c.monto) AS monto
                FROM cuotas c
                WHERE c.estado <> 'CANCELADA' AND c.fecha_vencimiento BETWEEN :desde AND :hasta
                GROUP BY semana
                """, desde, hasta);
    }

    /**
     * {@inheritDoc}
     * <p>
     * Neto de cada pago = monto × tasa / (100 + tasa), con la proporción redondeada a 10 decimales y el
     * resultado a 2 (mitad hacia arriba), igual que se calculaba en Java.
     */
    @Override
    public Map<LocalDate, IngresoMensual> ingresosPorMes(LocalDate desde, LocalDate hasta) {
        Map<LocalDate, IngresoMensual> ingresos = new HashMap<>();
        jdbc.query("""
                SELECT CAST(DATE_TRUNC('month', pg.fecha_pago) AS DATE) AS mes,
                       SUM(pg.monto) AS bruto,
                       SUM(ROUND(pg.monto * ROUND(p.tasa_interes / (p.tasa_interes + 100), 10), 2)) AS neto
                FROM pagos pg
                JOIN cuotas c ON c.id = pg.cuota_id
                JOIN prestamos p ON p.id = c.prestamo_id
                WHERE pg.anulado = FALSE AND pg.fecha_pago BETWEEN :desde AND :hasta
                GROUP BY mes
                """, rango(desde, hasta),
                rs -> {
                    ingresos.put(rs.getObject("mes", LocalDate.class),
                            new IngresoMensual(rs.getBigDecimal("bruto"), rs.getBigDecimal("neto")));
                });
        return ingresos;
    }

    private Map<Integer, BigDecimal> montoPorSemana(String sql, LocalDate desde, LocalDate hasta) {
        Map<Integer, BigDecimal> montos = new HashMap<>();
        jdbc.query(sql, rango(desde, hasta),
                rs -> {
                    montos.put(rs.getInt("semana"), rs.getBigDecimal("monto"));
                });
        return montos;
    }

    private static MapSqlParameterSource rango(LocalDate desde, LocalDate hasta) {
        return new MapSqlParameterSource().addValue("desde", desde).addValue("hasta", hasta);
    }
}
