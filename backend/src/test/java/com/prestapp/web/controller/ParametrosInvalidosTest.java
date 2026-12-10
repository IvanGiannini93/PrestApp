package com.prestapp.web.controller;

import com.prestapp.IntegrationTest;
import com.prestapp.TestTokens;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Parámetros inválidos: 400 con mensaje en español, sin detalles internos de Java.
 */
@IntegrationTest
class ParametrosInvalidosTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestTokens tokens;

    @Test
    void unEstadoInvalidoEnElListadoDeAdminResponde400ConLosValoresValidos() throws Exception {
        mockMvc.perform(get("/api/v1/prestamos?estado=FOO").header("Authorization", tokens.admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", allOf(
                        containsString("'estado'"),
                        containsString("ACTIVO, COMPLETADO, EN_MORA, CANCELADO"),
                        not(containsString("com.prestapp")),
                        not(containsString("enum")))));
    }

    @Test
    void elEstadoNoDistingueMayusculas() throws Exception {
        mockMvc.perform(get("/api/v1/prestamos?estado=en_mora").header("Authorization", tokens.admin()))
                .andExpect(status().isOk());
    }

    @Test
    void unEstadoInvalidoEnElHistorialDelPortalResponde400() throws Exception {
        mockMvc.perform(get("/api/v1/mi-historial?estado=FOO")
                        .header("Authorization", tokens.cliente("cli-parametros@test.com", null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Valores válidos")));
    }

    @Test
    void unNumeroDePaginaQueNoEsNumeroResponde400() throws Exception {
        mockMvc.perform(get("/api/v1/prestamos?page=abc").header("Authorization", tokens.admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Valor inválido para 'page'"));
    }
}
