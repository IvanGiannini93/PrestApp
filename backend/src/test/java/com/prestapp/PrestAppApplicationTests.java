package com.prestapp;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test de contexto de la aplicación.
 * <p>
 * Verifica que el contexto levanta contra un Postgres real y que Flyway
 * aplicó todas las migraciones (Hibernate valida el esquema contra las entidades).
 * </p>
 */
@IntegrationTest
class PrestAppApplicationTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoads() {
    }

    @Test
    void flywayAplicaTodasLasMigraciones() {
        Integer fallidas = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = false", Integer.class);
        Integer aplicadas = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = true AND version IS NOT NULL",
                Integer.class);

        assertThat(fallidas).isZero();
        assertThat(aplicadas).isGreaterThanOrEqualTo(12);
    }
}
