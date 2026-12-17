package com.prestapp.web.controller;

import com.prestapp.TestDatos;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Cambiar la contraseña invalida los tokens emitidos antes.
 */
@IntegrationTest
class TokenRevocacionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    private String username;

    @BeforeEach
    void crearUsuario() {
        username = "rev-" + UUID.randomUUID().toString().substring(0, 8);
        usuarioRepository.save(Usuario.builder()
                .prestamistaId(com.prestapp.TestDatos.PRESTAMISTA_INICIAL)
                .username(username)
                .password(passwordEncoder.encode("clave-inicial"))
                .rol(Rol.ADMIN)
                .build());
    }

    @Test
    void despuesDeCambiarLaContrasenaElTokenAnteriorRecibe401YElNuevoFunciona() throws Exception {
        String tokenViejo = login("clave-inicial");
        mockMvc.perform(get("/api/v1/auth/perfil").header("Authorization", tokenViejo))
                .andExpect(status().isOk());

        String respuesta = mockMvc.perform(patch("/api/v1/auth/cambiar-password")
                        .header("Authorization", tokenViejo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"clave-inicial\",\"newPassword\":\"clave-nueva\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String tokenNuevo = "Bearer " + objectMapper.readTree(respuesta).at("/data/token").asText();

        mockMvc.perform(get("/api/v1/auth/perfil").header("Authorization", tokenViejo))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/auth/perfil").header("Authorization", tokenNuevo))
                .andExpect(status().isOk());
    }

    @Test
    void siElUsuarioYaNoExisteSuTokenDejaDeServir() throws Exception {
        String token = login("clave-inicial");
        Usuario usuario = usuarioRepository.findByPrestamistaIdAndUsername(TestDatos.PRESTAMISTA_INICIAL, username).orElseThrow();
        usuario.setUsername(username + "-renombrado");
        usuarioRepository.save(usuario);

        mockMvc.perform(get("/api/v1/auth/perfil").header("Authorization", token))
                .andExpect(status().isUnauthorized());
    }

    private String login(String password) throws Exception {
        String respuesta = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + objectMapper.readTree(respuesta).at("/data/token").asText();
    }
}
