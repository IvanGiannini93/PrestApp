package com.prestapp.application.usecase;

import com.prestapp.application.tenant.DominioBase;
import com.prestapp.application.tenant.OperacionDePlataforma;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.repository.PrestamistaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Decide para qué dominios el proxy (Caddy con <i>on-demand TLS</i>) puede pedir un certificado: el dominio base,
 * el panel ({@code admin.<dominio>}) y el subdominio de cada prestamista existente. Así un prestamista nuevo tiene
 * HTTPS sin tocar el servidor, y un subdominio inventado no consigue certificado (ni llega a la app).
 */
@Service
@RequiredArgsConstructor
public class CertificadosUseCase {

    private final PrestamistaRepository prestamistaRepository;
    private final DominioBase dominioBase;

    /**
     * @param dominio dominio para el que se pide el certificado (el que manda Caddy en {@code ?domain=})
     * @return si se puede emitir: dominio base, panel o subdominio de un prestamista existente (también suspendido:
     *         su login tiene que poder explicarlo)
     */
    @OperacionDePlataforma
    @Transactional(readOnly = true)
    public boolean permitido(String dominio) {
        if (dominioBase.esElDominio(dominio)) {
            return true;
        }
        String slug = dominioBase.subdominio(dominio);
        if (slug == null) {
            return false;
        }
        return slug.equals(Prestamista.SLUG_PLATAFORMA) || prestamistaRepository.findBySlug(slug).isPresent();
    }
}
