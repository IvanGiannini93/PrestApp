package com.prestapp.web.controller;

import com.prestapp.application.port.Mail;
import com.prestapp.TestDatos;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestTokens;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Acceso inicial del cliente: un solo camino, el enlace de invitación por mail (sin contraseña temporal).
 */
@IntegrationTest
class ClienteAccesoInicialTest {

    private static final Pattern ENLACE = Pattern.compile("https://\\S+/invitacion/[A-Za-z0-9_-]+");
    private static final String TELEFONO = "11 5555-1234";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestTokens tokens;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmailService emailService;

    private String email;

    @BeforeEach
    void setUp() {
        email = "c" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
    }

    @Test
    void elClienteRecibeSoloLaInvitacionYUnaContrasenaQueNadieConoce() throws Exception {
        registrarCliente();
        Mail mail = mailEnviado();

        assertThat(mail.cuerpo()).contains("Elegir mi contraseña: ").doesNotContain("Contraseña temporal");
        Matcher enlace = ENLACE.matcher(mail.cuerpo());
        assertThat(enlace.find()).as("el mail trae la invitación").isTrue();
        assertThat(mail.html()).contains("href=\"" + enlace.group());

        Usuario usuario = usuarioRepository.findByPrestamistaIdAndUsername(TestDatos.PRESTAMISTA_INICIAL, email).orElseThrow();
        assertThat(passwordEncoder.matches("1155551234", usuario.getPassword())).isFalse();
        assertThat(usuario.getDebeCambiarPassword()).isTrue();
    }

    @Test
    void reenviarAccesoMandaOtraInvitacionYNoTocaLaContrasena() throws Exception {
        long clienteId = registrarCliente();
        String primera = enlaceEnviado();
        String contrasena = usuarioRepository.findByPrestamistaIdAndUsername(TestDatos.PRESTAMISTA_INICIAL, email)
                .orElseThrow().getPassword();

        clearInvocations(emailService);
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/v1/clientes/{id}/reenviar-acceso", clienteId)
                        .header("Authorization", tokens.admin()))
                .andExpect(status().isOk());
        String segunda = enlaceEnviado();

        assertThat(segunda).isNotEqualTo(primera);
        mockMvc.perform(get("/api/v1/invitaciones/{token}", primera.substring(primera.lastIndexOf('/') + 1)))
                .andExpect(status().isNotFound());
        assertThat(usuarioRepository.findByPrestamistaIdAndUsername(TestDatos.PRESTAMISTA_INICIAL, email)
                .orElseThrow().getPassword()).isEqualTo(contrasena);
    }

    private long registrarCliente() throws Exception {
        String body = """
                {"nombre":"Ana","apellido":"Prueba","documento":"%s","telefono":"%s","email":"%s"}
                """.formatted(UUID.randomUUID().toString().substring(0, 10), TELEFONO, email);
        return post("/api/v1/clientes", tokens.admin(), body).at("/data/id").asLong();
    }

    private Mail mailEnviado() {
        ArgumentCaptor<Mail> mail = ArgumentCaptor.forClass(Mail.class);
        verify(emailService, atLeastOnce()).enviarDespuesDelCommit(mail.capture());
        return mail.getAllValues().stream().filter(enviado -> email.equals(enviado.destino()))
                .reduce((anterior, ultimo) -> ultimo).orElseThrow();
    }

    private String enlaceEnviado() {
        Matcher m = ENLACE.matcher(mailEnviado().cuerpo());
        assertThat(m.find()).as("el mail trae la invitación").isTrue();
        return m.group();
    }

    private JsonNode post(String url, String authorization, String body) throws Exception {
        var request = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
        if (authorization != null) {
            request.header("Authorization", authorization);
        }
        String respuesta = mockMvc.perform(request)
                .andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta);
    }
}
