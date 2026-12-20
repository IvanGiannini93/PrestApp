package com.prestapp.application.usecase;

import com.prestapp.application.dto.response.PrestamistaPublicoResponse;
import com.prestapp.application.exception.ResourceNotFoundException;
import com.prestapp.application.service.MarcaDelPrestamista;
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
    private final MarcaDelPrestamista marcas;

    /**
     * @param slug identificador del prestamista
     * @return marca y estado, para la pantalla de login
     * @throws ResourceNotFoundException si no existe (o es el slug reservado del panel de plataforma)
     */
    @OperacionDePlataforma
    @Transactional(readOnly = true)
    public PrestamistaPublicoResponse publico(String slug) {
        String normalizado = Prestamista.normalizarSlug(slug);
        Prestamista prestamista = prestamistaRepository.findBySlug(normalizado)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el prestamista '" + slug + "'"));
        return marcas.de(prestamista);
    }
}
