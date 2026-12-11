package com.prestapp.infrastructure.config;

import com.prestapp.application.config.ReglasPrestamo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Reloj de la aplicación y reglas de préstamos.
 * <p>
 * Todo el código toma "hoy" y "ahora" de este {@link Clock} ({@code LocalDate.now(clock)}), en la zona
 * {@code app.zona-horaria}. Los tests lo reemplazan por un reloj fijo.
 */
@Configuration
@EnableConfigurationProperties(ReglasPrestamo.class)
public class TiempoConfig {

    /**
     * @param zona zona horaria del negocio ({@code app.zona-horaria})
     * @return reloj del sistema en esa zona
     */
    @Bean
    public Clock clock(@Value("${app.zona-horaria}") String zona) {
        return Clock.system(ZoneId.of(zona));
    }
}
