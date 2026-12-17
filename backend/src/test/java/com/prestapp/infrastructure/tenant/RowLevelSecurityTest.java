package com.prestapp.infrastructure.tenant;

import com.fasterxml.jackson.databind.JsonNode;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestcontainersConfiguration;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.repository.PrestamistaRepository;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Segunda cerradura: Postgres (Row Level Security, V21) aísla a los prestamistas también para el SQL propio, que no
 * pasa por el filtro de JPA.
 */
@IntegrationTest
class RowLevelSecurityTest {

    private static final String CLIENTES_DE = "SELECT count(*) FROM clientes WHERE id = ?";

    @MockBean
    private EmailService emailService;

    @Autowired
    private TestDatos datos;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PrestamistaRepository prestamistaRepository;

    private long clienteA;
    private long prestamistaB;

    @BeforeEach
    void dosPrestamistas() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 2);
        clienteA = prestamo.get("clienteId").asLong();
        prestamistaB = prestamistaRepository.save(Prestamista.builder()
                .nombre("Prestamista B").slug("rls-" + UUID.randomUUID().toString().substring(0, 8)).build()).getId();
    }

    @Test
    void elSqlPropioSoloVeLasFilasDelPrestamistaDeLaConexion() {
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(prestamistaB)) {
            assertThat(jdbcTemplate.queryForObject(CLIENTES_DE, Long.class, clienteA)).isZero();
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT count(*) FROM cuotas WHERE prestamista_id = ?", Long.class, TestDatos.PRESTAMISTA_INICIAL))
                    .isZero();
            assertThat(jdbcTemplate.update("UPDATE clientes SET telefono = '0' WHERE id = ?", clienteA)).isZero();
        }
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(TestDatos.PRESTAMISTA_INICIAL)) {
            assertThat(jdbcTemplate.queryForObject(CLIENTES_DE, Long.class, clienteA)).isEqualTo(1);
        }
        assertThat(jdbcTemplate.queryForObject(CLIENTES_DE, Long.class, clienteA))
                .as("contexto de plataforma").isEqualTo(1);
    }

    @Test
    void unaFilaConElPrestamistaDeOtroEsRechazadaPorLaBase() {
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(prestamistaB)) {
            assertThatThrownBy(() -> jdbcTemplate.update("""
                    INSERT INTO clientes (prestamista_id, documento, nombre, apellido, telefono, email, created_at, updated_at)
                    VALUES (?, ?, 'Ana', 'López', '1100000000', ?, now(), now())
                    """, TestDatos.PRESTAMISTA_INICIAL, "rls" + System.nanoTime() % 1_000_000_000L,
                    "rls-" + System.nanoTime() + "@test.com"))
                    .isInstanceOf(DataAccessException.class)
                    .hasStackTraceContaining("row-level security");
        }
    }

    @Test
    void elUsuarioDeLaAppNoPuedeDesactivarRlsNiCambiarElEsquema() {
        assertThatThrownBy(() -> jdbcTemplate.execute("ALTER TABLE clientes DISABLE ROW LEVEL SECURITY"))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbcTemplate.execute("DROP POLICY prestamista_aislado ON clientes"))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbcTemplate.execute("CREATE TABLE intruso (id int)"))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbcTemplate.update("DELETE FROM flyway_schema_history"))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void laAppSeConectaConUnUsuarioAlQueRlsLeAplicaYElDuenoSeRechaza() {
        assertThatCode(() -> VerificarUsuarioDeBase.verificar(jdbcTemplate)).doesNotThrowAnyException();

        PostgreSQLContainer<?> postgres = TestcontainersConfiguration.postgres();
        JdbcTemplate comoDueno = new JdbcTemplate(new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()));
        assertThatThrownBy(() -> VerificarUsuarioDeBase.verificar(comoDueno))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Row Level Security");
    }
}
