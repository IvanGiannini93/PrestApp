package com.prestapp.application.service;

import com.prestapp.application.dto.response.PrestamistaPublicoResponse;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.repository.LogoPrestamistaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.ZoneOffset;

/**
 * Marca de un prestamista (nombre visible, color y logo): la que muestran el login, el panel y el portal.
 */
@Service
@RequiredArgsConstructor
public class MarcaDelPrestamista {

    private final ConfiguracionPrestamistas configuraciones;
    private final LogoPrestamistaRepository logos;

    /**
     * @param prestamista prestamista
     * @return su marca y estado. El logo es una URL relativa con la versión (cambia con cada logo nuevo, así que el
     *         navegador puede cachearla para siempre), o {@code null} si no tiene
     */
    public PrestamistaPublicoResponse de(Prestamista prestamista) {
        var configuracion = configuraciones.de(prestamista.getId());
        String logo = logos.actualizadoDe(prestamista.getId())
                .map(cuando -> "/api/v1/prestamistas/" + prestamista.getSlug() + "/logo?v="
                        + cuando.toInstant(ZoneOffset.UTC).toEpochMilli())
                .orElse(null);
        return new PrestamistaPublicoResponse(prestamista.getSlug(), configuracion.nombreVisible(),
                prestamista.getEstado().name(), configuracion.color().name(), logo);
    }
}
