package com.prestapp.infrastructure.persistence;

import com.prestapp.domain.model.enums.EstadoPrestamista;
import com.prestapp.domain.repository.MetricasPlataformaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

/**
 * {@link MetricasPlataformaRepository} con SQL: cuenta en la base, sin leer filas de clientes ni de préstamos.
 * Corre en el contexto de plataforma (RLS con {@code app.prestamista_id = '0'}).
 */
@Repository
@RequiredArgsConstructor
public class JdbcMetricasPlataformaRepository implements MetricasPlataformaRepository {

    private static final String CONSULTA = """
            SELECT p.id, p.nombre, p.slug, p.estado, p.created_at,
                   (SELECT COUNT(*) FROM clientes c WHERE c.prestamista_id = p.id) AS clientes,
                   (SELECT COUNT(*) FROM prestamos pr
                     WHERE pr.prestamista_id = p.id AND pr.estado IN ('ACTIVO', 'EN_MORA')) AS prestamos_activos,
                   (SELECT MAX(u.ultimo_acceso) FROM usuarios u WHERE u.prestamista_id = p.id) AS ultimo_acceso,
                   (SELECT u.username FROM usuarios u WHERE u.prestamista_id = p.id AND u.rol = 'ADMIN'
                     ORDER BY u.id LIMIT 1) AS email_admin
            FROM prestamistas p
            """;

    private static final RowMapper<MetricasPrestamista> FILA = (rs, n) -> new MetricasPrestamista(
            rs.getLong("id"),
            rs.getString("nombre"),
            rs.getString("slug"),
            EstadoPrestamista.valueOf(rs.getString("estado")),
            fecha(rs.getTimestamp("created_at")),
            rs.getLong("clientes"),
            rs.getLong("prestamos_activos"),
            fecha(rs.getTimestamp("ultimo_acceso")),
            rs.getString("email_admin"));

    private final NamedParameterJdbcTemplate jdbc;

    /**
     * {@inheritDoc}
     */
    @Override
    public List<MetricasPrestamista> listar() {
        return jdbc.query(CONSULTA + " ORDER BY p.nombre, p.id", FILA);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public MetricasPrestamista de(long prestamistaId) {
        return jdbc.queryForObject(CONSULTA + " WHERE p.id = :id", new MapSqlParameterSource("id", prestamistaId),
                FILA);
    }

    private static LocalDateTime fecha(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }
}
