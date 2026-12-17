package com.prestapp.infrastructure.persistence;

import com.prestapp.domain.model.ConfiguracionPrestamista;
import com.prestapp.domain.repository.ConfiguracionPrestamistaRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Implementación JPA de {@link ConfiguracionPrestamistaRepository}. La tabla no lleva {@code @TenantId} (su id es el
 * prestamista): se busca siempre por prestamista explícito, con RLS por debajo.
 */
@Repository
public interface JpaConfiguracionPrestamistaRepository
        extends JpaRepository<ConfiguracionPrestamista, Long>, ConfiguracionPrestamistaRepository {
}
