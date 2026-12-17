package com.prestapp.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Orígenes CORS: por patrón de subdominio, sin lista fija de prestamistas.
 */
class CorsOrigenesTest {

    private final CorsConfig config = new CorsConfig();

    @Test
    void sinOrigenesConfiguradosPermiteElDominioBaseYCualquierSubdominioPorHttps() {
        CorsConfiguration cors = cors("", "prestapp.com.ar");

        assertThat(cors.checkOrigin("https://prestapp.com.ar")).isNotNull();
        assertThat(cors.checkOrigin("https://garcia.prestapp.com.ar")).isNotNull();
        assertThat(cors.checkOrigin("https://nuevo-prestamista.prestapp.com.ar")).isNotNull();
        assertThat(cors.checkOrigin("http://garcia.prestapp.com.ar")).isNull();
        assertThat(cors.checkOrigin("https://garcia.prestapp.com.ar.evil.com")).isNull();
        assertThat(cors.checkOrigin("https://evil.com")).isNull();
    }

    @Test
    void losOrigenesConfiguradosAdmitenPatronesYReemplazanAlDefault() {
        CorsConfiguration cors = cors("http://localhost:5173, https://*.otro.com", "prestapp.com.ar");

        assertThat(cors.checkOrigin("http://localhost:5173")).isNotNull();
        assertThat(cors.checkOrigin("https://a.otro.com")).isNotNull();
        assertThat(cors.checkOrigin("https://garcia.prestapp.com.ar")).isNull();
    }

    private CorsConfiguration cors(String origenes, String dominioBase) {
        CorsConfigurationSource source = config.corsConfigurationSource(origenes, dominioBase);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/clientes");
        return source.getCorsConfiguration(request);
    }
}
