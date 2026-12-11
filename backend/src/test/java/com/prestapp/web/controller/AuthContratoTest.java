package com.prestapp.web.controller;

import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestTokens;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Forma de las respuestas de login y perfil: {@code ApiResponse} con DTOs tipados.
 */
@IntegrationTest
class AuthContratoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestTokens tokens;

    @Autowired
    private TestDatos datos;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private EmailService emailService;

    @Test
    void loginRespondeApiResponseConLaSesion() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"test-admin-pass\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Login exitoso"))
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.rol").value("ADMIN"))
                .andExpect(jsonPath("$.data.username").value("admin"))
                .andExpect(jsonPath("$.data.debeCambiarPassword").value(false));
    }

    @Test
    void perfilDelAdminSinDatosDeCliente() throws Exception {
        mockMvc.perform(get("/api/v1/auth/perfil").header("Authorization", tokens.admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Perfil obtenido"))
                .andExpect(jsonPath("$.data.username").value("admin-tests"))
                .andExpect(jsonPath("$.data.rol").value("ADMIN"))
                .andExpect(jsonPath("$.data.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.data.documento").doesNotExist())
                .andExpect(jsonPath("$.data.nombre").doesNotExist());
    }

    @Test
    void perfilDeUnClientePersonaConNombreYApellido() throws Exception {
        long clienteId = datos.crearCliente();
        String email = jdbcTemplate.queryForObject("SELECT email FROM clientes WHERE id = ?", String.class, clienteId);
        String documento = jdbcTemplate.queryForObject("SELECT documento FROM clientes WHERE id = ?", String.class, clienteId);

        mockMvc.perform(get("/api/v1/auth/perfil").header("Authorization", tokens.cliente(email, clienteId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(email))
                .andExpect(jsonPath("$.data.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.data.nombre").value("Test"))
                .andExpect(jsonPath("$.data.apellido").value("Datos"))
                .andExpect(jsonPath("$.data.documento").value(documento))
                .andExpect(jsonPath("$.data.email").value(email))
                .andExpect(jsonPath("$.data.telefono").value("1100000000"))
                .andExpect(jsonPath("$.data.razonSocial").doesNotExist());
    }

    @Test
    void perfilSinSesionResponde401() throws Exception {
        mockMvc.perform(get("/api/v1/auth/perfil"))
                .andExpect(status().isUnauthorized());
    }
}
