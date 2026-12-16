package com.prestapp.infrastructure.tenant;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.domain.model.Cliente;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.ClienteRepository;
import com.prestapp.domain.repository.CuotaRepository;
import com.prestapp.domain.repository.PrestamistaRepository;
import com.prestapp.domain.repository.PrestamoRepository;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.infrastructure.external.EmailService;
import com.prestapp.infrastructure.security.JwtTokenProvider;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Primera cerradura: JPA filtra por el prestamista del usuario (o del contexto explícito) en consultas,
 * búsquedas por id y altas.
 */
@IntegrationTest
class FiltroPrestamistaJpaTest {

    @MockBean
    private EmailService emailService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TestDatos datos;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private PrestamistaRepository prestamistaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private PrestamoRepository prestamoRepository;

    @Autowired
    private CuotaRepository cuotaRepository;

    @PersistenceContext
    private EntityManager entityManager;

    private long prestamistaB;
    private String tokenB;
    private JsonNode prestamoDeA;

    @BeforeEach
    void dosPrestamistasConDatos() throws Exception {
        prestamoDeA = datos.crearPrestamo(1000, 10, 2);

        prestamistaB = prestamistaRepository.save(Prestamista.builder()
                .nombre("Prestamista B").slug("b-" + unico()).build()).getId();
        Usuario adminB = usuarioRepository.save(Usuario.builder()
                .prestamistaId(prestamistaB).username("admin-b-" + unico()).password("sin-login").rol(Rol.ADMIN)
                .build());
        tokenB = "Bearer " + jwtTokenProvider.generateToken(adminB.getUsername(), Rol.ADMIN, prestamistaB, null,
                false, adminB.getCredencialesVersion());
    }

    @Test
    void porLaApiUnPrestamistaNoVeNiTocaLoDeOtro() throws Exception {
        long clienteA = prestamoDeA.get("clienteId").asLong();
        long prestamoA = prestamoDeA.get("id").asLong();
        long cuotaA = prestamoDeA.at("/cuotas/0/id").asLong();

        mockMvc.perform(get("/api/v1/clientes/{id}", clienteA).header("Authorization", tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/prestamos/{id}", prestamoA).header("Authorization", tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/cuotas/{id}/pagos", cuotaA).header("Authorization", tokenB)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"medioPago\":\"EFECTIVO\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/prestamos").header("Authorization", tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"clienteId":%d,"monto":1000,"tasaInteres":10,"plazo":2,"frecuencia":"SEMANAL","fechaInicio":"%s","diasGracia":0}
                                """.formatted(clienteA, LocalDate.now().plusDays(7))))
                .andExpect(status().isNotFound());

        String clientesDeB = mockMvc.perform(get("/api/v1/clientes").param("size", "1000").header("Authorization", tokenB))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(clientesDeB).doesNotContain("\"id\":" + clienteA + ",");

        assertThat(datos.prestamo(prestamoA).at("/cuotas/0/estado").asText()).isEqualTo("PENDIENTE");
    }

    @Test
    void conElContextoDeOtroPrestamistaLosRepositoriosNoDevuelvenSusFilas() {
        long clienteA = prestamoDeA.get("clienteId").asLong();
        long prestamoA = prestamoDeA.get("id").asLong();

        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(prestamistaB)) {
            assertThat(clienteRepository.findById(clienteA)).isEmpty();
            assertThat(prestamoRepository.findById(prestamoA)).isEmpty();
            assertThat(cuotaRepository.findById(prestamoDeA.at("/cuotas/0/id").asLong())).isEmpty();
            assertThat(clienteRepository.findAll()).allMatch(c -> c.getPrestamistaId() == prestamistaB);
        }
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(TestDatos.PRESTAMISTA_INICIAL)) {
            assertThat(clienteRepository.findById(clienteA)).isPresent();
        }
    }

    @Test
    void unaCargaPorIdFueraDeLosRepositoriosTambienFallaConElPrestamistaDeOtro() {
        long clienteA = prestamoDeA.get("clienteId").asLong();
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(prestamistaB)) {
            assertThatThrownBy(() -> entityManager.find(Cliente.class, clienteA))
                    .hasStackTraceContaining("de otro prestamista");
        }
    }

    @Test
    void unAltaConElPrestamistaDeOtroEsRechazada() {
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(prestamistaB)) {
            assertThatThrownBy(() -> clienteRepository.save(Cliente.builder()
                    .prestamistaId(TestDatos.PRESTAMISTA_INICIAL)
                    .nombre("Ana").apellido("López").documento(unico()).telefono("1100000000")
                    .email("ajeno-" + unico() + "@test.com")
                    .build()))
                    .isInstanceOf(RuntimeException.class);
        }
    }

    @Test
    void unAltaSinPrestamistaTomaElDelContexto() {
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(prestamistaB)) {
            Cliente cliente = clienteRepository.save(Cliente.builder()
                    .nombre("Ana").apellido("López").documento(unico()).telefono("1100000000")
                    .email("ctx-" + unico() + "@test.com")
                    .build());
            assertThat(cliente.getPrestamistaId()).isEqualTo(prestamistaB);
        }
    }

    private static String unico() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
