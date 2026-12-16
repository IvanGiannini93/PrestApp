package com.prestapp.infrastructure.security;

import com.prestapp.IntegrationTest;
import com.prestapp.TestTokens;
import com.prestapp.domain.model.enums.Rol;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 401 cuando falta el token o no es válido; 403 solo para "autenticado sin permiso".
 */
@IntegrationTest
class SecurityErrorResponsesTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestTokens tokens;

    @Value("${app.jwt.secret}")
    private String secret;

    @Test
    void sinTokenResponde401() throws Exception {
        mockMvc.perform(get("/api/v1/clientes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void conTokenVencidoResponde401() throws Exception {
        JwtTokenProvider vencido = new JwtTokenProvider(secret, -60_000, -60_000);
        String token = vencido.generateToken("admin-tests", Rol.ADMIN, com.prestapp.TestDatos.PRESTAMISTA_INICIAL, null, false, 0);

        mockMvc.perform(get("/api/v1/clientes").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void conTokenFirmadoConOtraClaveResponde401() throws Exception {
        JwtTokenProvider otraClave = new JwtTokenProvider("otra-clave-de-al-menos-treinta-y-dos-bytes!!", 60_000, 60_000);
        String token = otraClave.generateToken("admin-tests", Rol.ADMIN, com.prestapp.TestDatos.PRESTAMISTA_INICIAL, null, false, 0);

        mockMvc.perform(get("/api/v1/clientes").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unClientePidiendoRecursosDeAdminRecibe403() throws Exception {
        mockMvc.perform(get("/api/v1/clientes").header("Authorization", tokens.cliente("cli-sin-permiso@test.com", null)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Acceso denegado"));
    }
}
