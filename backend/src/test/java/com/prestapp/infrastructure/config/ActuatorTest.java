package com.prestapp.infrastructure.config;

import com.prestapp.IntegrationTest;
import com.prestapp.TestTokens;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Actuator: health e info públicos y sin detalles; el resto no se expone.
 */
@IntegrationTest
class ActuatorTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestTokens tokens;

    @Test
    void healthRespondeUpSinAutenticacionYSinDetalles() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
        mockMvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk());
    }

    @Test
    void infoEsPublico() throws Exception {
        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.app.name").value("PrestApp"));
    }

    @Test
    void unaUrlInexistenteResponde404YNo500() throws Exception {
        mockMvc.perform(get("/api/v1/no-existe").header("Authorization", tokens.admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Recurso no encontrado"));
    }

    @Test
    void losDemasEndpointsDeActuatorNoEstanExpuestos() throws Exception {
        // Ni siquiera un admin los ve: no están expuestos (404), no solo protegidos.
        mockMvc.perform(get("/actuator/env").header("Authorization", tokens.admin()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/actuator/beans").header("Authorization", tokens.admin()))
                .andExpect(status().isNotFound());
    }
}
