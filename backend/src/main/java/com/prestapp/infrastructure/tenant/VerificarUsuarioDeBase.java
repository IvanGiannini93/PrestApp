package com.prestapp.infrastructure.tenant;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Al arrancar, verifica que la app se conecte con un usuario al que Row Level Security le aplique: ni superusuario,
 * ni con BYPASSRLS, ni dueño de las tablas. Si no, no arranca: el aislamiento entre prestamistas quedaría
 * solo en manos de la aplicación.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class VerificarUsuarioDeBase implements ApplicationRunner {

    static final String CONSULTA = """
            SELECT r.rolsuper OR r.rolbypassrls
                   OR EXISTS (SELECT 1 FROM pg_tables
                              WHERE schemaname = 'public' AND tablename = 'clientes' AND tableowner = current_user)
            FROM pg_roles r
            WHERE r.rolname = current_user
            """;

    private final JdbcTemplate jdbcTemplate;

    /**
     * {@inheritDoc}
     */
    @Override
    public void run(ApplicationArguments args) {
        verificar(jdbcTemplate);
    }

    /**
     * @param jdbc conexión a verificar
     * @throws IllegalStateException si el usuario de la conexión saltea Row Level Security
     */
    static void verificar(JdbcTemplate jdbc) {
        Boolean salteaRls = jdbc.queryForObject(CONSULTA, Boolean.class);
        if (!Boolean.FALSE.equals(salteaRls)) {
            throw new IllegalStateException("La aplicación se conecta a la base con un usuario que saltea Row Level "
                    + "Security (superusuario, BYPASSRLS o dueño de las tablas). Usá el usuario de la app "
                    + "(DB_APP_USERNAME / DB_APP_PASSWORD) en spring.datasource y el dueño solo en spring.flyway.");
        }
    }
}
