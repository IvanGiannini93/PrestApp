package com.prestapp.infrastructure.tenant;

import com.prestapp.application.service.ConfiguracionPrestamistas;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

/**
 * Reloj de la aplicación: el instante es el del sistema y la zona, la del prestamista vigente (usuario del pedido o
 * {@link ContextoPrestamista}), así que {@code LocalDate.now(clock)} es el "hoy" de ese prestamista. Sin prestamista
 * (o en el contexto de plataforma), la zona de la plantilla ({@code app.zona-horaria}).
 */
public class RelojPorPrestamista extends Clock {

    private final ObjectProvider<ConfiguracionPrestamistas> configuraciones;

    /**
     * @param configuraciones configuración de cada prestamista (se resuelve al usarse: el reloj se crea antes)
     */
    public RelojPorPrestamista(ObjectProvider<ConfiguracionPrestamistas> configuraciones) {
        this.configuraciones = configuraciones;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ZoneId getZone() {
        ConfiguracionPrestamistas config = configuraciones.getObject();
        Optional<Long> prestamista = PrestamistaTenantResolver.prestamistaVigente()
                .filter(id -> id != ContextoPrestamista.PLATAFORMA);
        return prestamista.map(id -> config.de(id).zona()).orElseGet(config::zonaPorDefecto);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.system(zone);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Instant instant() {
        return Instant.now();
    }
}
