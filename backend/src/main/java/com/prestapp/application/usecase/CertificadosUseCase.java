package com.prestapp.application.usecase;

import com.prestapp.application.tenant.OperacionDePlataforma;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.repository.PrestamistaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Decide para qué dominios el proxy (Caddy con <i>on-demand TLS</i>) puede pedir un certificado: el dominio base,
 * el panel ({@code admin.<dominio>}) y el subdominio de cada prestamista existente. Así un prestamista nuevo tiene
 * HTTPS sin tocar el servidor, y un subdominio inventado no consigue certificado (ni llega a la app).
 */
@Service
public class CertificadosUseCase {

    private final PrestamistaRepository prestamistaRepository;
    private final String dominioBase;

    /**
     * @param prestamistaRepository prestamistas
     * @param dominioBase           dominio de la app sin subdominio ({@code app.tenancy.dominio-base})
     */
    public CertificadosUseCase(PrestamistaRepository prestamistaRepository,
                               @Value("${app.tenancy.dominio-base:}") String dominioBase) {
        this.prestamistaRepository = prestamistaRepository;
        this.dominioBase = dominioBase == null ? "" : dominioBase.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * @param dominio dominio para el que se pide el certificado (el que manda Caddy en {@code ?domain=})
     * @return si se puede emitir: dominio base, panel o subdominio de un prestamista existente (también suspendido:
     *         su login tiene que poder explicarlo)
     */
    @OperacionDePlataforma
    @Transactional(readOnly = true)
    public boolean permitido(String dominio) {
        if (dominioBase.isEmpty() || dominio == null) {
            return false;
        }
        String pedido = dominio.trim().toLowerCase(Locale.ROOT);
        if (pedido.equals(dominioBase)) {
            return true;
        }
        String sufijo = "." + dominioBase;
        if (!pedido.endsWith(sufijo)) {
            return false;
        }
        String slug = pedido.substring(0, pedido.length() - sufijo.length());
        if (slug.isEmpty() || slug.contains(".")) {
            return false;
        }
        return slug.equals(Prestamista.SLUG_PLATAFORMA) || prestamistaRepository.findBySlug(slug).isPresent();
    }
}
