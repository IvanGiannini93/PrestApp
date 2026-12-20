package com.prestapp.infrastructure.persistence;

import com.prestapp.domain.model.LogoPrestamista;
import com.prestapp.domain.repository.LogoPrestamistaRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Implementación JPA de {@link LogoPrestamistaRepository}. Como la configuración, la tabla no lleva {@code @TenantId}
 * (su id es el prestamista): se busca siempre por prestamista explícito, con RLS por debajo.
 */
@Repository
public interface JpaLogoPrestamistaRepository
        extends JpaRepository<LogoPrestamista, Long>, LogoPrestamistaRepository {

    @Override
    @Query("select l.updatedAt from LogoPrestamista l where l.prestamistaId = :prestamistaId")
    Optional<LocalDateTime> actualizadoDe(Long prestamistaId);

    @Override
    @Modifying
    @Query("delete from LogoPrestamista l where l.prestamistaId = :prestamistaId")
    void deleteByPrestamistaId(Long prestamistaId);
}
