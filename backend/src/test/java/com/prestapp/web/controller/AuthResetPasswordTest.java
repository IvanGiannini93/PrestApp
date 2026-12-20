package com.prestapp.web.controller;

import com.prestapp.application.port.Mail;
import com.prestapp.TestDatos;
import com.prestapp.IntegrationTest;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.infrastructure.external.EmailService;
import com.prestapp.application.exception.InvalidResetCodeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Recuperación de contraseña: código ligado al usuario, de un solo uso, con límite de intentos y vencimiento.
 */
@IntegrationTest
class AuthResetPasswordTest {

    private static final Pattern CODIGO = Pattern.compile("es: ([A-Z0-9]{8})");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private EmailService emailService;

    private String username;

    @BeforeEach
    void setUp() {
        clearInvocations(emailService);
        username = nuevoUsuario();
    }

    @Test
    void conElCodigoCorrectoCambiaLaContrasenaYElCodigoNoSirveDosVeces() throws Exception {
        String codigo = solicitarCodigo(username);
        assertThat(usuario(username).getResetToken()).isNotEqualTo(codigo);

        resetear(username, codigo, "nueva-clave-1").andExpect(status().isOk());
        assertThat(passwordEncoder.matches("nueva-clave-1", usuario(username).getPassword())).isTrue();

        resetear(username, codigo, "nueva-clave-2")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(InvalidResetCodeException.MENSAJE));
        assertThat(passwordEncoder.matches("nueva-clave-1", usuario(username).getPassword())).isTrue();
    }

    @Test
    void elBotonDelMailTraeElCodigoYElUsuarioEnElFragmentoParaRecuperarEnUnPaso() throws Exception {
        String codigo = solicitarCodigo(username);
        ArgumentCaptor<Mail> mail = ArgumentCaptor.forClass(Mail.class);
        verify(emailService, atLeastOnce()).enviarDespuesDelCommit(mail.capture());
        Mail enviado = mail.getAllValues().stream().filter(m -> username.equals(m.destino()))
                .reduce((anterior, ultimo) -> ultimo).orElseThrow();

        String enlace = "/recuperar-password#codigo=" + codigo + "&usuario="
                + java.net.URLEncoder.encode(username, java.nio.charset.StandardCharsets.UTF_8);
        assertThat(enviado.cuerpo()).contains("Elegir contraseña nueva: ").contains(enlace);
        assertThat(enviado.html()).contains("Elegir contraseña nueva").contains(enlace.replace("&", "&amp;"));
    }

    @Test
    void elCodigoDeOtroUsuarioSeRechaza() throws Exception {
        String otro = nuevoUsuario();
        String codigoDelOtro = solicitarCodigo(otro);
        solicitarCodigo(username);

        resetear(username, codigoDelOtro, "intruso-123").andExpect(status().isBadRequest());

        assertThat(passwordEncoder.matches("intruso-123", usuario(username).getPassword())).isFalse();
    }

    @Test
    void despuesDeCincoIntentosFallidosElCodigoCorrectoTambienSeRechaza() throws Exception {
        String codigo = solicitarCodigo(username);

        for (int i = 0; i < 5; i++) {
            resetear(username, "ZZZZZZZZ", "lo-que-sea").andExpect(status().isBadRequest());
        }

        resetear(username, codigo, "nueva-clave").andExpect(status().isBadRequest());
        assertThat(usuario(username).getResetToken()).isNull();
    }

    @Test
    void unCodigoVencidoSeRechaza() throws Exception {
        String codigo = solicitarCodigo(username);
        Usuario usuario = usuario(username);
        usuario.setResetTokenExpiry(LocalDateTime.now().minusMinutes(1));
        usuarioRepository.save(usuario);

        resetear(username, codigo, "nueva-clave").andExpect(status().isBadRequest());
    }

    @Test
    void solicitarParaUnUsuarioInexistenteRespondeIgualYNoMandaMail() throws Exception {
        clearInvocations(emailService);
        mockMvc.perform(post("/api/v1/auth/recuperar-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nadie-%s@test.com\"}".formatted(UUID.randomUUID())))
                .andExpect(status().isOk());

        org.mockito.Mockito.verifyNoInteractions(emailService);
    }

    private String nuevoUsuario() {
        String user = "reset-" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        usuarioRepository.save(Usuario.builder()
                .prestamistaId(com.prestapp.TestDatos.PRESTAMISTA_INICIAL)
                .username(user)
                .password(passwordEncoder.encode("clave-original"))
                .rol(Rol.CLIENTE)
                .build());
        return user;
    }

    private String solicitarCodigo(String user) throws Exception {
        clearInvocations(emailService);
        mockMvc.perform(post("/api/v1/auth/recuperar-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\"}".formatted(user)))
                .andExpect(status().isOk());

        ArgumentCaptor<Mail> mail = ArgumentCaptor.forClass(Mail.class);
        verify(emailService, atLeastOnce()).enviarDespuesDelCommit(mail.capture());
        String cuerpo = mail.getAllValues().stream().filter(enviado -> user.equals(enviado.destino()))
                .reduce((anterior, ultimo) -> ultimo).orElseThrow().cuerpo();
        Matcher m = CODIGO.matcher(cuerpo);
        assertThat(m.find()).as("el mail trae el código").isTrue();
        return m.group(1);
    }

    private ResultActions resetear(String user, String codigo, String nueva) throws Exception {
        String body = "{\"username\":\"%s\",\"token\":\"%s\",\"newPassword\":\"%s\"}".formatted(user, codigo, nueva);
        return mockMvc.perform(post("/api/v1/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private Usuario usuario(String user) {
        return usuarioRepository.findByPrestamistaIdAndUsername(TestDatos.PRESTAMISTA_INICIAL, user).orElseThrow();
    }
}
