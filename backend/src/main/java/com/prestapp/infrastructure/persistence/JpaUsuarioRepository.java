package com.prestapp.infrastructure.persistence;

import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.repository.UsuarioRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Implementación JPA del repositorio de usuarios.
 * <p>
 * Extiende {@link JpaRepository} para operaciones CRUD estándar
 * e implementa {@link UsuarioRepository} para cumplir con el contrato
 * definido en la capa de dominio.
 * </p>
 */
@Repository
public interface JpaUsuarioRepository extends JpaRepository<Usuario, Long>, UsuarioRepository {

    /**
     * {@inheritDoc}
     */
    @Override
    boolean existsByPrestamistaIdAndUsername(Long prestamistaId, String username);

    /**
     * Por id, con consulta y no con {@code EntityManager.find}: la búsqueda por id de Hibernate no aplica el
     * filtro por prestamista ({@code @TenantId}), las consultas sí.
     */
    @Override
    @Query("SELECT u FROM Usuario u WHERE u.id = :id")
    Optional<Usuario> findById(@Param("id") Long id);
}
