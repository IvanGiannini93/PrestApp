package com.prestapp.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Configuración CORS.
 * <p>
 * El front de cada prestamista se sirve desde su subdominio y llama a la API en el mismo origen (nginx hace de
 * proxy), así que CORS solo importa para otros clientes. Los orígenes salen de {@code app.cors.allowed-origins}:
 * separados por coma, admiten patrones ({@code https://*.prestapp.com.ar}). Vacío, con dominio base, se permiten
 * {@code https://<dominio>} y {@code https://*.<dominio>}: un prestamista nuevo no requiere tocar la configuración.
 * </p>
 */
@Configuration
public class CorsConfig {

    /**
     * Configura los orígenes, métodos y headers permitidos.
     *
     * @param allowedOrigins orígenes o patrones permitidos separados por coma
     * @param dominioBase    dominio de la app ({@code app.tenancy.dominio-base}), para el valor por defecto
     * @return fuente de configuración CORS
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:}") String allowedOrigins,
            @Value("${app.tenancy.dominio-base:}") String dominioBase) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(origenes(allowedOrigins, dominioBase));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }

    /**
     * @param allowedOrigins orígenes configurados (separados por coma)
     * @param dominioBase    dominio base
     * @return los configurados o, si no hay, los del dominio base y sus subdominios
     */
    static List<String> origenes(String allowedOrigins, String dominioBase) {
        List<String> configurados = allowedOrigins == null ? List.of() : Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();
        if (!configurados.isEmpty() || dominioBase == null || dominioBase.isBlank()) {
            return configurados;
        }
        String dominio = dominioBase.trim().toLowerCase();
        return List.of("https://" + dominio, "https://*." + dominio);
    }
}
