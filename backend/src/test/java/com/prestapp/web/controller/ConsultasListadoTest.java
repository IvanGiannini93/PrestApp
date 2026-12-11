package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestTokens;
import com.prestapp.infrastructure.external.EmailService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Los listados no hacen N+1: la cantidad de consultas no crece con el tamaño de la página ni con la cantidad
 * de préstamos del cliente. Cuenta los statements con las estadísticas de Hibernate.
 */
@IntegrationTest
@TestPropertySource(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class ConsultasListadoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestTokens tokens;

    @Autowired
    private TestDatos datos;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @MockBean
    private EmailService emailService;

    private Statistics estadisticas;

    @BeforeEach
    void setUp() {
        estadisticas = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    }

    @Test
    void elListadoDePrestamosHaceLasMismasConsultasConPaginasDe2YDe12() throws Exception {
        for (int i = 0; i < 12; i++) {
            datos.crearPrestamo(1000, 10, 3);
        }

        long conPaginaDe2 = consultas(get("/api/v1/prestamos?estado=ACTIVO&size=2")
                .header("Authorization", tokens.admin()), 2);
        long conPaginaDe12 = consultas(get("/api/v1/prestamos?estado=ACTIVO&size=12")
                .header("Authorization", tokens.admin()), 12);

        assertThat(conPaginaDe12).isEqualTo(conPaginaDe2);
        assertThat(conPaginaDe12).isLessThanOrEqualTo(5);
    }

    @Test
    void elPortalHaceLasMismasConsultasConUnoOTresPrestamos() throws Exception {
        String unPrestamo = tokenDeClienteConPrestamos(1);
        String tresPrestamos = tokenDeClienteConPrestamos(3);

        assertThat(consultas(get("/api/v1/mi-prestamo").header("Authorization", tresPrestamos), 3))
                .isEqualTo(consultas(get("/api/v1/mi-prestamo").header("Authorization", unPrestamo), 1));
        assertThat(consultas(get("/api/v1/mis-cuotas").header("Authorization", tresPrestamos), 9))
                .isEqualTo(consultas(get("/api/v1/mis-cuotas").header("Authorization", unPrestamo), 3));
    }

    /** Ejecuta el request, verifica cuántos elementos trae y devuelve cuántos statements SQL hizo. */
    private long consultas(MockHttpServletRequestBuilder request, int elementosEsperados) throws Exception {
        estadisticas.clear();
        String json = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long statements = estadisticas.getPrepareStatementCount();

        JsonNode data = objectMapper.readTree(json).get("data");
        JsonNode elementos = data.has("content") ? data.get("content") : data;
        assertThat(elementos.size()).isEqualTo(elementosEsperados);
        return statements;
    }

    /** Crea un cliente con {@code cantidad} préstamos de 3 cuotas y devuelve un token suyo. */
    private String tokenDeClienteConPrestamos(int cantidad) throws Exception {
        long clienteId = datos.crearCliente();
        String inicio = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")).plusDays(7).toString();
        for (int i = 0; i < cantidad; i++) {
            mockMvc.perform(post("/api/v1/prestamos")
                            .header("Authorization", tokens.admin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"clienteId":%d,"monto":1000,"tasaInteres":10,"plazo":3,"frecuencia":"SEMANAL","fechaInicio":"%s","diasGracia":0}
                                    """.formatted(clienteId, inicio)))
                    .andExpect(status().isCreated());
        }
        String email = jdbcTemplate.queryForObject("SELECT email FROM clientes WHERE id = ?", String.class, clienteId);
        return tokens.cliente(email, clienteId);
    }
}
