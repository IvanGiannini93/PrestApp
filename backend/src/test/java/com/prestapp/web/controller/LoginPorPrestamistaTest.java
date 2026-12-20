package com.prestapp.web.controller;

import com.prestapp.application.port.Mail;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import com.prestapp.application.exception.PrestamistaSuspendidoException;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.EstadoPrestamista;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.PrestamistaRepository;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.infrastructure.external.EmailService;
import com.prestapp.infrastructure.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Login, bloqueo y recuperación de contraseña por prestamista: el prestamista sale del subdominio
 * ({@code <slug>.prestapp.test} en tests) o del campo explícito {@code prestamista} (app mobile).
 */
@IntegrationTest
class LoginPorPrestamistaTest {

    private static final String DOMINIO = "prestapp.test";
    private static final Pattern CODIGO = Pattern.compile("es: ([A-Z0-9]{8})");

    @MockBean
    private EmailService emailService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TestDatos datos;

    @Autowired
    private PrestamistaRepository prestamistaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private OtroPrestamista a;
    private OtroPrestamista b;
    private String slugA;
    private String slugB;
    /** La misma persona (mismo email) es admin en A y en B, con contraseñas distintas. */
    private String email;

    @BeforeEach
    void mismaPersonaEnDosPrestamistas() {
        a = datos.nuevoPrestamista();
        b = datos.nuevoPrestamista();
        slugA = prestamistaRepository.findById(a.id()).orElseThrow().getSlug();
        slugB = prestamistaRepository.findById(b.id()).orElseThrow().getSlug();
        email = "persona-" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        crearUsuario(a.id(), "clave-en-a");
        crearUsuario(b.id(), "clave-en-b");
    }

    @Test
    void laMismaPersonaEntraADosPrestamistasConContrasenasDistintasYCadaSesionVeLoSuyo() throws Exception {
        String sesionA = token(login(null, slugA, "clave-en-a").andExpect(status().isOk()));
        login(null, slugA, "clave-en-b").andExpect(status().isUnauthorized());
        String sesionB = token(login(null, slugB, "clave-en-b").andExpect(status().isOk()));

        assertThat(jwtTokenProvider.getPrestamistaId(sesionA)).isEqualTo(a.id());
        assertThat(jwtTokenProvider.getPrestamistaId(sesionB)).isEqualTo(b.id());

        long clienteDeA = datos.crearCliente(a.token());
        assertThat(clientes(sesionA)).contains("\"id\":" + clienteDeA + ",");
        assertThat(clientes(sesionB)).doesNotContain("\"id\":" + clienteDeA + ",");
    }

    @Test
    void porSubdominio() throws Exception {
        String sesion = token(login(slugA + "." + DOMINIO, null, "clave-en-a").andExpect(status().isOk()));
        assertThat(jwtTokenProvider.getPrestamistaId(sesion)).isEqualTo(a.id());

        login(slugB + "." + DOMINIO, null, "clave-en-a").andExpect(status().isUnauthorized());
    }

    @Test
    void siElSubdominioYElSlugNoCoincidenSeRechaza() throws Exception {
        login(slugA + "." + DOMINIO, slugB, "clave-en-a")
                .andExpect(status().isBadRequest());
    }

    @Test
    void elBloqueoPorIntentosEnUnPrestamistaNoAfectaAlMismoEmailEnOtro() throws Exception {
        for (int i = 0; i < 5; i++) {
            login(null, slugA, "incorrecta").andExpect(status().isUnauthorized());
        }
        login(null, slugA, "clave-en-a").andExpect(status().isUnauthorized());
        login(null, slugB, "clave-en-b").andExpect(status().isOk());
    }

    @Test
    void unPrestamistaSuspendidoRespondeConUnMensajeClaro() throws Exception {
        Prestamista prestamista = prestamistaRepository.findById(a.id()).orElseThrow();
        prestamista.setEstado(EstadoPrestamista.SUSPENDIDO);
        prestamistaRepository.save(prestamista);

        login(null, slugA, "clave-en-a")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(PrestamistaSuspendidoException.MENSAJE));
    }

    @Test
    void unPrestamistaInexistenteDa404YElPanelDePlataformaNoDejaEntrar() throws Exception {
        login(null, "no-existe-" + UUID.randomUUID().toString().substring(0, 8), "x")
                .andExpect(status().isNotFound());
        // admin.<dominio> es el panel de SUPERADMIN (#75): un admin de prestamista no entra.
        loginComo("admin." + DOMINIO, null, a.usernameAdmin(), TestDatos.PASSWORD_ADMIN)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void laRecuperacionDeContrasenaEsPorPrestamista() throws Exception {
        String codigoA = solicitarCodigo(slugA);
        assertThat(usuario(b.id()).getResetToken()).as("el homónimo de B no recibe código").isNull();

        reset(slugB, codigoA, "intruso-123").andExpect(status().isBadRequest());
        assertThat(passwordEncoder.matches("clave-en-b", usuario(b.id()).getPassword())).isTrue();

        reset(slugA, codigoA, "nueva-en-a").andExpect(status().isOk());
        assertThat(passwordEncoder.matches("nueva-en-a", usuario(a.id()).getPassword())).isTrue();
        assertThat(passwordEncoder.matches("clave-en-b", usuario(b.id()).getPassword())).isTrue();
    }

    @Test
    void elEndpointPublicoDaNombreEstadoYColorDelPrestamista() throws Exception {
        mockMvc.perform(get("/api/v1/prestamistas/{slug}", slugA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slug").value(slugA))
                .andExpect(jsonPath("$.data.nombre").isNotEmpty())
                .andExpect(jsonPath("$.data.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.data.color").value("VERDE"));
        mockMvc.perform(get("/api/v1/prestamistas/{slug}", "no-existe"))
                .andExpect(status().isNotFound());
    }

    @Test
    void ningunPrestamistaPuedeUsarUnSubdominioReservado() {
        assertThatThrownBy(() -> prestamistaRepository.save(Prestamista.builder()
                .nombre("Intruso").slug(Prestamista.SLUG_PLATAFORMA).build()))
                .isInstanceOf(RuntimeException.class);
    }

    // ----- Ayudas -----------------------------------------------------------------------------------------------

    private void crearUsuario(long prestamistaId, String clave) {
        usuarioRepository.save(Usuario.builder()
                .prestamistaId(prestamistaId).username(email).password(passwordEncoder.encode(clave)).rol(Rol.ADMIN)
                .build());
    }

    private Usuario usuario(long prestamistaId) {
        return usuarioRepository.findByPrestamistaIdAndUsername(prestamistaId, email).orElseThrow();
    }

    /** Login de la persona del test, por subdominio (host), slug explícito o ambos (los que no sean null). */
    private ResultActions login(String host, String slug, String clave) throws Exception {
        return loginComo(host, slug, email, clave);
    }

    private ResultActions loginComo(String host, String slug, String username, String clave) throws Exception {
        String body = slug == null
                ? "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, clave)
                : "{\"username\":\"%s\",\"password\":\"%s\",\"prestamista\":\"%s\"}".formatted(username, clave, slug);
        MockHttpServletRequestBuilder pedido = post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON).content(body);
        if (host != null) {
            pedido.header("Host", host);
        }
        return mockMvc.perform(pedido);
    }

    private String token(ResultActions respuesta) throws Exception {
        return objectMapper.readTree(respuesta.andReturn().getResponse().getContentAsString())
                .at("/data/token").asText();
    }

    private String clientes(String token) throws Exception {
        return mockMvc.perform(get("/api/v1/clientes").param("size", "100").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private String solicitarCodigo(String slug) throws Exception {
        clearInvocations(emailService);
        mockMvc.perform(post("/api/v1/auth/recuperar-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"prestamista\":\"%s\"}".formatted(email, slug)))
                .andExpect(status().isOk());
        ArgumentCaptor<Mail> mail = ArgumentCaptor.forClass(Mail.class);
        verify(emailService, atLeastOnce()).enviarDespuesDelCommit(mail.capture());
        String cuerpo = mail.getAllValues().stream().filter(enviado -> email.equals(enviado.destino()))
                .reduce((anterior, ultimo) -> ultimo).orElseThrow().cuerpo();
        Matcher m = CODIGO.matcher(cuerpo);
        assertThat(m.find()).as("el mail trae el código").isTrue();
        return m.group(1);
    }

    private ResultActions reset(String slug, String codigo, String nueva) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"token\":\"%s\",\"newPassword\":\"%s\",\"prestamista\":\"%s\"}"
                        .formatted(email, codigo, nueva, slug)));
    }
}
