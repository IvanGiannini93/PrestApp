package com.prestapp.infrastructure.persistence;

import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.repository.PrestamistaRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Implementación JPA del repositorio de prestamistas.
 */
@Repository
public interface JpaPrestamistaRepository extends JpaRepository<Prestamista, Long>, PrestamistaRepository {
}
