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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Acceso inicial del cliente: contraseña aleatoria por mail y cambio obligatorio en el primer login.
 */
@IntegrationTest
class ClienteAccesoInicialTest {

    private static final Pattern CONTRASENA = Pattern.compile("Contraseña temporal: (\\S+)");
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
    void elClienteRecibeUnaContrasenaAleatoriaYDebeCambiarlaAntesDeUsarElPortal() throws Exception {
        long clienteId = registrarCliente();
        String temporal = contrasenaEnviada();

        Usuario usuario = usuarioRepository.findByPrestamistaIdAndUsername(TestDatos.PRESTAMISTA_INICIAL, email).orElseThrow();
        assertThat(passwordEncoder.matches("1155551234", usuario.getPassword())).isFalse();
        assertThat(usuario.getDebeCambiarPassword()).isTrue();

        JsonNode login = post("/api/v1/auth/login", null,
                "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(email, temporal));
        assertThat(login.at("/data/debeCambiarPassword").asBoolean()).isTrue();
        String tokenRestringido = "Bearer " + login.at("/data/token").asText();

        mockMvc.perform(get("/api/v1/mi-prestamo").header("Authorization", tokenRestringido))
                .andExpect(status().isForbidden());

        String respuesta = mockMvc.perform(patch("/api/v1/auth/cambiar-password")
                        .header("Authorization", tokenRestringido)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"%s\",\"newPassword\":\"mi-clave-nueva\"}".formatted(temporal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.debeCambiarPassword").value(false))
                .andReturn().getResponse().getContentAsString();
        String tokenNuevo = "Bearer " + objectMapper.readTree(respuesta).at("/data/token").asText();

        mockMvc.perform(get("/api/v1/mi-prestamo").header("Authorization", tokenNuevo))
                .andExpect(status().isOk());
        assertThat(usuarioRepository.findByPrestamistaIdAndUsername(TestDatos.PRESTAMISTA_INICIAL, email).orElseThrow().getDebeCambiarPassword()).isFalse();
        assertThat(clienteId).isPositive();
    }

    @Test
    void reenviarAccesoGeneraOtraContrasenaYVuelveAPedirElCambio() throws Exception {
        long clienteId = registrarCliente();
        String primera = contrasenaEnviada();

        Usuario usuario = usuarioRepository.findByPrestamistaIdAndUsername(TestDatos.PRESTAMISTA_INICIAL, email).orElseThrow();
        usuario.setDebeCambiarPassword(false);
        usuarioRepository.save(usuario);

        clearInvocations(emailService);
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/v1/clientes/{id}/reenviar-acceso", clienteId)
                        .header("Authorization", tokens.admin()))
                .andExpect(status().isOk());
        String segunda = contrasenaEnviada();

        Usuario actualizado = usuarioRepository.findByPrestamistaIdAndUsername(TestDatos.PRESTAMISTA_INICIAL, email).orElseThrow();
        assertThat(segunda).isNotEqualTo(primera);
        assertThat(passwordEncoder.matches(segunda, actualizado.getPassword())).isTrue();
        assertThat(actualizado.getDebeCambiarPassword()).isTrue();
    }

    private long registrarCliente() throws Exception {
        String body = """
                {"nombre":"Ana","apellido":"Prueba","documento":"%s","telefono":"%s","email":"%s"}
                """.formatted(UUID.randomUUID().toString().substring(0, 10), TELEFONO, email);
        return post("/api/v1/clientes", tokens.admin(), body).at("/data/id").asLong();
    }

    private String contrasenaEnviada() {
        ArgumentCaptor<Mail> mail = ArgumentCaptor.forClass(Mail.class);
        verify(emailService, atLeastOnce()).enviarDespuesDelCommit(mail.capture());
        String cuerpo = mail.getAllValues().stream().filter(enviado -> email.equals(enviado.destino()))
                .reduce((anterior, ultimo) -> ultimo).orElseThrow().cuerpo();
        Matcher m = CONTRASENA.matcher(cuerpo);
        assertThat(m.find()).as("el mail trae la contraseña temporal").isTrue();
        return m.group(1);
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
