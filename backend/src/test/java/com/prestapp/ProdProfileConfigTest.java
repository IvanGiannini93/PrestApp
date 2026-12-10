package com.prestapp;

import com.prestapp.infrastructure.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Configuración de producción: sin secretos por defecto y con validación del secreto JWT.
 */
class ProdProfileConfigTest {

    @Test
    void conPerfilProdYSinVariablesLaAppNoArranca() {
        assertThatThrownBy(() -> new SpringApplicationBuilder(PrestAppApplication.class)
                .profiles("prod")
                .web(WebApplicationType.NONE)
                .properties("spring.main.banner-mode=off")
                .run())
                .hasStackTraceContaining("Could not resolve placeholder");
    }

    @Test
    void unSecretoJwtCortoFrenaElArranque() {
        assertThatThrownBy(() -> new JwtTokenProvider("corto", 1000, 1000))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET")
                .hasMessageContaining("32 bytes");
    }
}
