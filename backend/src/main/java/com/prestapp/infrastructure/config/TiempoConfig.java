package com.prestapp.infrastructure.config;

import com.prestapp.application.config.ReglasPrestamo;
import com.prestapp.application.service.ConfiguracionPrestamistas;
import com.prestapp.infrastructure.tenant.RelojPorPrestamista;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Reloj de la aplicación y reglas de préstamos.
 * <p>
 * Todo el código toma "hoy" y "ahora" de este {@link Clock} ({@code LocalDate.now(clock)}), en la zona del prestamista
 * vigente ({@link RelojPorPrestamista}; sin prestamista, {@code app.zona-horaria}). Los tests lo reemplazan por un reloj fijo.
 */
@Configuration
@EnableConfigurationProperties(ReglasPrestamo.class)
public class TiempoConfig {

    /**
     * @param configuraciones configuración de cada prestamista (su zona horaria)
     * @return reloj del sistema en la zona del prestamista vigente
     */
    @Bean
    public Clock clock(ObjectProvider<ConfiguracionPrestamistas> configuraciones) {
        return new RelojPorPrestamista(configuraciones);
    }
}
