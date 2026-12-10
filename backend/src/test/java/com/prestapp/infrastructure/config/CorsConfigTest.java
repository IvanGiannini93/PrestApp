package com.prestapp.infrastructure.config;

import com.prestapp.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Los orígenes de CORS salen de {@code app.cors.allowed-origins}.
 */
@IntegrationTest
@TestPropertySource(properties = "app.cors.allowed-origins=https://app.ejemplo.com, https://otra.ejemplo.com")
class CorsConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void permiteLosOrigenesConfigurados() throws Exception {
        mockMvc.perform(options("/api/v1/auth/login")
                        .header("Origin", "https://otra.ejemplo.com")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://otra.ejemplo.com"));
    }

    @Test
    void rechazaUnOrigenNoConfigurado() throws Exception {
        mockMvc.perform(options("/api/v1/auth/login")
                        .header("Origin", "https://malicioso.com")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }
}
