package com.prestapp.domain.repository;

import com.prestapp.domain.model.ConfiguracionPrestamista;

import java.util.Optional;

/**
 * Repositorio de la configuración de cada prestamista.
 */
public interface ConfiguracionPrestamistaRepository {

    /**
     * @param prestamistaId prestamista
     * @return su configuración, si ya se creó
     */
    Optional<ConfiguracionPrestamista> findByPrestamistaId(Long prestamistaId);

    /**
     * @param configuracion configuración a guardar (alta o cambio)
     * @return la configuración guardada
     */
    ConfiguracionPrestamista save(ConfiguracionPrestamista configuracion);
}
