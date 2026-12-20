package com.prestapp.application.usecase;

import com.prestapp.application.dto.response.PrestamistaPublicoResponse;
import com.prestapp.application.exception.ResourceNotFoundException;
import com.prestapp.application.service.ConfiguracionPrestamistas;
import com.prestapp.application.tenant.OperacionDePlataforma;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.repository.PrestamistaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


/**
 * Consultas públicas sobre prestamistas (sin usuario: se resuelven en el contexto de plataforma).
 */
@Service
@RequiredArgsConstructor
public class PrestamistaUseCase {

    private final PrestamistaRepository prestamistaRepository;
    private final ConfiguracionPrestamistas configuraciones;

    /**
     * @param slug identificador del prestamista
     * @return nombre y estado, para la pantalla de login
     * @throws ResourceNotFoundException si no existe (o es el slug reservado del panel de plataforma)
     */
    @OperacionDePlataforma
    @Transactional(readOnly = true)
    public PrestamistaPublicoResponse publico(String slug) {
        String normalizado = Prestamista.normalizarSlug(slug);
        Prestamista prestamista = prestamistaRepository.findBySlug(normalizado)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el prestamista '" + slug + "'"));
        var configuracion = configuraciones.de(prestamista.getId());
        return new PrestamistaPublicoResponse(prestamista.getSlug(), configuracion.nombreVisible(),
                prestamista.getEstado().name(), configuracion.color().name());
    }
}
