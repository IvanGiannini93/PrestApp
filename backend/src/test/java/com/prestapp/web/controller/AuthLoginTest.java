package com.prestapp.web.controller;

import com.prestapp.TestDatos;
import com.prestapp.IntegrationTest;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.application.exception.AuthenticationFailedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Login: bloqueo por intentos fallidos (5 intentos → 15 minutos) y respuesta única 401.
 */
@IntegrationTest
class AuthLoginTest {

    private static final String PASSWORD = "clave-correcta";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String username;

    @BeforeEach
    void crearUsuario() {
        username = "login-" + UUID.randomUUID().toString().substring(0, 8);
        usuarioRepository.save(Usuario.builder()
                .prestamistaId(com.prestapp.TestDatos.PRESTAMISTA_INICIAL)
                .username(username)
                .password(passwordEncoder.encode(PASSWORD))
                .rol(Rol.ADMIN)
                .build());
    }

    @Test
    void cincoIntentosFallidosBloqueanLaCuentaAunqueDespuesLaClaveSeaCorrecta() throws Exception {
        for (int i = 0; i < 5; i++) {
            login(username, "incorrecta").andExpect(status().isUnauthorized());
        }

        Usuario usuario = usuario();
        assertThat(usuario.getIntentosFallidos()).isEqualTo(5);
        assertThat(usuario.getBloqueadoHasta()).isAfter(LocalDateTime.now().plusMinutes(14));

        login(username, PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(AuthenticationFailedException.MENSAJE));
    }

    @Test
    void unLoginExitosoReiniciaElContador() throws Exception {
        login(username, "incorrecta").andExpect(status().isUnauthorized());
        login(username, "incorrecta").andExpect(status().isUnauthorized());
        assertThat(usuario().getIntentosFallidos()).isEqualTo(2);

        login(username, PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());

        assertThat(usuario().getIntentosFallidos()).isZero();
    }

    @Test
    void conElBloqueoVencidoElConteoEmpiezaDeNuevo() throws Exception {
        Usuario usuario = usuario();
        usuario.setIntentosFallidos(5);
        usuario.setBloqueadoHasta(LocalDateTime.now().minusMinutes(1));
        usuarioRepository.save(usuario);

        login(username, "incorrecta").andExpect(status().isUnauthorized());

        Usuario actualizado = usuario();
        assertThat(actualizado.getIntentosFallidos()).isEqualTo(1);
        assertThat(actualizado.getBloqueadoHasta()).isNull();
    }

    @Test
    void usuarioInexistenteRespondeIgualQueClaveIncorrecta() throws Exception {
        login("no-existe-" + UUID.randomUUID(), "lo-que-sea")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(AuthenticationFailedException.MENSAJE));
        login(username, "incorrecta")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(AuthenticationFailedException.MENSAJE));
    }

    private ResultActions login(String user, String password) throws Exception {
        String body = "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(user, password);
        return mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private Usuario usuario() {
        return usuarioRepository.findByPrestamistaIdAndUsername(TestDatos.PRESTAMISTA_INICIAL, username).orElseThrow();
    }
}
