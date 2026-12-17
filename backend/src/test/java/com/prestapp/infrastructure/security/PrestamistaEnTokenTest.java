package com.prestapp.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestTokens;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.EstadoPrestamista;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.PrestamistaRepository;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * El prestamista viaja firmado en el token (claim {@code pid}) y el filtro lo valida en cada request.
 */
@IntegrationTest
class PrestamistaEnTokenTest {

    @MockBean
    private EmailService emailService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private TestTokens tokens;

    @Autowired
    private PrestamistaRepository prestamistaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JdbcTemplate jdbc;

    private Prestamista otro;
    private Usuario adminDelOtro;

    @BeforeEach
    void crearOtroPrestamistaConSuAdmin() {
        otro = prestamistaRepository.save(Prestamista.builder()
                .nombre("Otro prestamista")
                .slug("tok-" + unico())
                .build());
        adminDelOtro = usuarioRepository.save(Usuario.builder()
                .prestamistaId(otro.getId())
                .username("admin-" + unico())
                .password("sin-login")
                .rol(Rol.ADMIN)
                .build());
    }

    @Test
    void elLoginFirmaElPrestamistaDelUsuarioEnElToken() throws Exception {
        String respuesta = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"test-admin-pass\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(respuesta).at("/data/token").asText();

        assertThat(jwtTokenProvider.getPrestamistaId(token)).isEqualTo(TestDatos.PRESTAMISTA_INICIAL);
    }

    @Test
    void unTokenSinPrestamistaEsRechazado() throws Exception {
        tokens.admin();
        String token = jwtTokenProvider.generateToken("admin-tests", Rol.ADMIN, null, null, false, 0);

        mockMvc.perform(get("/api/v1/clientes").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unTokenConElPrestamistaDeOtroEsRechazado() throws Exception {
        tokens.admin();
        String token = jwtTokenProvider.generateToken("admin-tests", Rol.ADMIN, otro.getId(), null, false, 0);

        mockMvc.perform(get("/api/v1/clientes").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unTokenConUnPrestamistaInexistenteEsRechazado() throws Exception {
        tokens.admin();
        String token = jwtTokenProvider.generateToken("admin-tests", Rol.ADMIN, 999_999L, null, false, 0);

        mockMvc.perform(get("/api/v1/clientes").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void conElPrestamistaSuspendidoSusTokensDejanDeValerHastaReactivarlo() throws Exception {
        String token = tokenDe(adminDelOtro);
        mockMvc.perform(get("/api/v1/clientes").header("Authorization", token))
                .andExpect(status().isOk());

        cambiarEstado(EstadoPrestamista.SUSPENDIDO);
        mockMvc.perform(get("/api/v1/clientes").header("Authorization", token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(JwtAuthenticationFilter.MENSAJE_PRESTAMISTA_SUSPENDIDO));

        cambiarEstado(EstadoPrestamista.ACTIVO);
        mockMvc.perform(get("/api/v1/clientes").header("Authorization", token))
                .andExpect(status().isOk());
    }

    @Test
    void elClienteQueRegistraUnAdminQuedaEnElPrestamistaDeSuToken() throws Exception {
        String unico = unico();
        String respuesta = mockMvc.perform(post("/api/v1/clientes")
                        .header("Authorization", tokenDe(adminDelOtro))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Ana","apellido":"López","documento":"%s","telefono":"1100000000","email":"tok-%s@test.com"}
                                """.formatted(unico, unico)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long clienteId = objectMapper.readTree(respuesta).at("/data/id").asLong();

        assertThat(jdbc.queryForObject("SELECT prestamista_id FROM clientes WHERE id = ?", Long.class, clienteId))
                .isEqualTo(otro.getId());
        assertThat(jdbc.queryForObject("SELECT prestamista_id FROM usuarios WHERE cliente_id = ?", Long.class, clienteId))
                .isEqualTo(otro.getId());
    }

    @Test
    void unTokenSoloValeEnElSubdominioDeSuPrestamista() throws Exception {
        String token = tokenDe(adminDelOtro);
        mockMvc.perform(get("/api/v1/clientes").header("Authorization", token)
                        .header("Host", otro.getSlug() + ".prestapp.test"))
                .andExpect(status().isOk());
        // Sin subdominio (localhost, app mobile) no hay nada que comparar.
        mockMvc.perform(get("/api/v1/clientes").header("Authorization", token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/clientes").header("Authorization", token)
                        .header("Host", "inicial.prestapp.test"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(JwtAuthenticationFilter.MENSAJE_OTRO_SUBDOMINIO));
        mockMvc.perform(get("/api/v1/clientes").header("Authorization", token)
                        .header("Host", "admin.prestapp.test"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elTokenDelSuperadminSoloValeEnElPanelDePlataforma() throws Exception {
        Usuario superadmin = usuarioRepository.findSuperadmin("admin").orElseThrow();
        String token = tokenDe(superadmin);
        mockMvc.perform(get("/api/v1/plataforma/prestamistas").header("Authorization", token)
                        .header("Host", "admin.prestapp.test"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/plataforma/prestamistas").header("Authorization", token)
                        .header("Host", "inicial.prestapp.test"))
                .andExpect(status().isUnauthorized());
    }

    private void cambiarEstado(EstadoPrestamista estado) {
        Prestamista prestamista = prestamistaRepository.findById(otro.getId()).orElseThrow();
        prestamista.setEstado(estado);
        prestamistaRepository.save(prestamista);
    }

    private String tokenDe(Usuario usuario) {
        return "Bearer " + jwtTokenProvider.generateToken(usuario.getUsername(), usuario.getRol(),
                usuario.getPrestamistaId(), usuario.getClienteId(), false, usuario.getCredencialesVersion());
    }

    private static String unico() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
