package com.prestapp.infrastructure.persistence;

import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.repository.UsuarioRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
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

    /**
     * {@inheritDoc}
     */
    @Override
    @Query("SELECT u FROM Usuario u WHERE u.prestamistaId IS NULL AND u.rol = com.prestapp.domain.model.enums.Rol.SUPERADMIN"
            + " AND u.username = :username")
    Optional<Usuario> findSuperadmin(@Param("username") String username);

    /**
     * {@inheritDoc}
     */
    @Override
    @Modifying
    @Transactional
    @Query(value = "INSERT INTO usuarios (prestamista_id, username, password, rol, created_at)"
            + " VALUES (NULL, :username, :passwordHash, 'SUPERADMIN', CURRENT_TIMESTAMP)", nativeQuery = true)
    void crearSuperadmin(@Param("username") String username, @Param("passwordHash") String passwordHash);

    /**
     * {@inheritDoc}
     */
    @Override
    @Query("SELECT u FROM Usuario u WHERE u.prestamistaId = :prestamistaId"
            + " AND u.rol = com.prestapp.domain.model.enums.Rol.ADMIN ORDER BY u.id")
    List<Usuario> findAdmins(@Param("prestamistaId") Long prestamistaId);
}
