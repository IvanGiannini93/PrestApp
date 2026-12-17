package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestTokens;
import com.prestapp.domain.model.Cliente;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.ClienteRepository;
import com.prestapp.domain.repository.PrestamistaRepository;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Modelo multi-tenant (V20): cada fila tiene prestamista y la unicidad es por prestamista.
 */
@IntegrationTest
class PrestamistasModeloTest {

    @MockBean
    private EmailService emailService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestTokens tokens;

    @Autowired
    private TestDatos datos;

    @Autowired
    private PrestamistaRepository prestamistaRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JdbcTemplate jdbc;

    private Prestamista otro;

    @BeforeEach
    void crearOtroPrestamista() {
        otro = prestamistaRepository.save(Prestamista.builder()
                .nombre("Otro prestamista")
                .slug("otro-" + unico())
                .build());
    }

    @Test
    void laMigracionCreaElPrestamistaInicialYNoQuedanFilasSinPrestamista() {
        assertThat(prestamistaRepository.findBySlug(Prestamista.SLUG_INICIAL))
                .hasValueSatisfying(p -> assertThat(p.getId()).isEqualTo(TestDatos.PRESTAMISTA_INICIAL));
        for (String tabla : new String[]{"clientes", "prestamos", "cuotas", "pagos"}) {
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM " + tabla + " WHERE prestamista_id IS NULL", Long.class))
                    .as(tabla).isZero();
        }
        assertThat(jdbc.queryForObject(
                "SELECT prestamista_id FROM usuarios WHERE username = 'admin' AND rol = 'ADMIN'", Long.class))
                .isEqualTo(TestDatos.PRESTAMISTA_INICIAL);
        // El superadmin (V24, AdminInitializer) es el único usuario sin prestamista.
        assertThat(jdbc.queryForList("SELECT rol FROM usuarios WHERE prestamista_id IS NULL", String.class))
                .containsExactly("SUPERADMIN");
    }

    @Test
    void clientePrestamoCuotasPagoYUsuarioQuedanEnElPrestamistaDelAdmin() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 2);
        datos.pagar(prestamo.at("/cuotas/0/id").asLong());
        long prestamoId = prestamo.get("id").asLong();
        long clienteId = prestamo.get("clienteId").asLong();

        assertThat(prestamistaDe("clientes", "id = ?", clienteId)).isEqualTo(TestDatos.PRESTAMISTA_INICIAL);
        assertThat(prestamistaDe("prestamos", "id = ?", prestamoId)).isEqualTo(TestDatos.PRESTAMISTA_INICIAL);
        assertThat(jdbc.queryForList("SELECT DISTINCT prestamista_id FROM cuotas WHERE prestamo_id = ?", Long.class, prestamoId))
                .containsExactly(TestDatos.PRESTAMISTA_INICIAL);
        assertThat(jdbc.queryForList(
                "SELECT DISTINCT p.prestamista_id FROM pagos p JOIN cuotas c ON c.id = p.cuota_id WHERE c.prestamo_id = ?",
                Long.class, prestamoId))
                .containsExactly(TestDatos.PRESTAMISTA_INICIAL);
        assertThat(prestamistaDe("usuarios", "cliente_id = ?", clienteId)).isEqualTo(TestDatos.PRESTAMISTA_INICIAL);
    }

    @Test
    void elMismoDocumentoYEmailSePuedenCargarEnOtroPrestamista() throws Exception {
        String documento = unico();
        String email = "dos-" + unico() + "@test.com";
        clienteRepository.save(cliente(otro.getId(), documento, email));

        registrarCliente(documento, email).andExpect(status().isCreated());
    }

    @Test
    void enElMismoPrestamistaElDocumentoYElEmailSiguenSiendoUnicos() throws Exception {
        String documento = unico();
        String email = "uno-" + unico() + "@test.com";
        registrarCliente(documento, email).andExpect(status().isCreated());

        registrarCliente(documento, "otro-" + email).andExpect(status().isConflict());
        registrarCliente(unico(), email).andExpect(status().isConflict());
        assertThatThrownBy(() -> clienteRepository.save(cliente(TestDatos.PRESTAMISTA_INICIAL, documento, "x-" + email)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void elUsernameEsUnicoPorPrestamista() {
        String username = "u-" + unico() + "@test.com";
        usuarioRepository.save(usuario(TestDatos.PRESTAMISTA_INICIAL, username));
        usuarioRepository.save(usuario(otro.getId(), username));

        assertThat(usuarioRepository.findByPrestamistaIdAndUsername(otro.getId(), username)).isPresent();
        assertThatThrownBy(() -> usuarioRepository.save(usuario(otro.getId(), username)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void unUsuarioQueNoEsSuperadminNecesitaPrestamista() {
        assertThatThrownBy(() -> usuarioRepository.save(usuario(null, "sin-" + unico())))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void elSlugDelPrestamistaEsUnicoYConFormatoDeSubdominio() {
        assertThatThrownBy(() -> prestamistaRepository.save(Prestamista.builder()
                .nombre("Duplicado").slug(otro.getSlug()).build()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> prestamistaRepository.save(Prestamista.builder()
                .nombre("Mal slug").slug("Con Espacios").build()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Long prestamistaDe(String tabla, String condicion, long valor) {
        return jdbc.queryForObject("SELECT prestamista_id FROM " + tabla + " WHERE " + condicion, Long.class, valor);
    }

    private ResultActions registrarCliente(String documento, String email) throws Exception {
        String body = """
                {"nombre":"Ana","apellido":"López","documento":"%s","telefono":"1100000000","email":"%s"}
                """.formatted(documento, email);
        return mockMvc.perform(post("/api/v1/clientes")
                .header("Authorization", tokens.admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private static Cliente cliente(Long prestamistaId, String documento, String email) {
        return Cliente.builder()
                .prestamistaId(prestamistaId)
                .nombre("Ana").apellido("López")
                .documento(documento).telefono("1100000000").email(email)
                .build();
    }

    private static Usuario usuario(Long prestamistaId, String username) {
        return Usuario.builder()
                .prestamistaId(prestamistaId)
                .username(username)
                .password("sin-login")
                .rol(Rol.CLIENTE)
                .build();
    }

    private static String unico() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
