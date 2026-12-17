package com.prestapp;

import org.springframework.boot.autoconfigure.flyway.FlywayConnectionDetails;
import org.springframework.boot.autoconfigure.jdbc.JdbcConnectionDetails;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Postgres efímero para los tests de integración.
 * <p>
 * Un único contenedor por JVM, reutilizado por todos los contextos de Spring.
 * Flyway aplica las migraciones reales sobre él con el superusuario del contenedor (dueño), y la app se conecta,
 * como en producción, con el usuario sin privilegios que crea el callback afterMigrate: Row Level Security aplica.
 * </p>
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    /** Usuario de la app (default de {@code DB_APP_USERNAME} / {@code DB_APP_PASSWORD}). */
    public static final String USUARIO_APP = "prestapp_app";
    public static final String PASSWORD_APP = "prestapp_app";

    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:15-alpine"));

    static {
        POSTGRES.start();
    }

    /**
     * @return conexión de la app: el contenedor, con el usuario sin privilegios
     */
    @Bean
    JdbcConnectionDetails conexionDeLaApp() {
        return new JdbcConnectionDetails() {
            @Override
            public String getUsername() {
                return USUARIO_APP;
            }

            @Override
            public String getPassword() {
                return PASSWORD_APP;
            }

            @Override
            public String getJdbcUrl() {
                return POSTGRES.getJdbcUrl();
            }
        };
    }

    /**
     * @return conexión de Flyway: el contenedor, con su superusuario (dueño del esquema)
     */
    @Bean
    FlywayConnectionDetails conexionDeFlyway() {
        return new FlywayConnectionDetails() {
            @Override
            public String getUsername() {
                return POSTGRES.getUsername();
            }

            @Override
            public String getPassword() {
                return POSTGRES.getPassword();
            }

            @Override
            public String getJdbcUrl() {
                return POSTGRES.getJdbcUrl();
            }
        };
    }

    /**
     * @return el contenedor, para tests que necesitan conectarse con otro usuario
     */
    public static PostgreSQLContainer<?> postgres() {
        return POSTGRES;
    }
}
