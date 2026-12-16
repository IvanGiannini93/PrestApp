package com.prestapp.infrastructure.persistence;

import com.prestapp.domain.model.Cliente;
import com.prestapp.domain.repository.ClienteRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Implementación JPA del repositorio de clientes.
 * <p>
 * Extiende {@link JpaRepository} para obtener operaciones CRUD estándar
 * e implementa {@link ClienteRepository} para cumplir con el contrato
 * definido en la capa de dominio.
 * </p>
 */
@Repository
public interface JpaClienteRepository extends JpaRepository<Cliente, Long>, ClienteRepository {

    /**
     * Por id, con consulta y no con {@code EntityManager.find}: la búsqueda por id de Hibernate no aplica el
     * filtro por prestamista ({@code @TenantId}), las consultas sí.
     */
    @Override
    @Query("SELECT c FROM Cliente c WHERE c.id = :id")
    Optional<Cliente> findById(@Param("id") Long id);
}
