package com.prestapp.infrastructure.persistence;

import com.prestapp.domain.model.Prestamo;
import com.prestapp.domain.model.enums.EstadoPrestamo;
import com.prestapp.domain.repository.PrestamoRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Implementación JPA del repositorio de préstamos.
 * <p>
 * Extiende {@link JpaRepository} para operaciones CRUD estándar
 * e implementa {@link PrestamoRepository} para cumplir con el contrato
 * definido en la capa de dominio.
 * </p>
 */
@Repository
public interface JpaPrestamoRepository extends JpaRepository<Prestamo, Long>, PrestamoRepository {

    /**
     * {@inheritDoc}
     */
    @Override
    @EntityGraph(attributePaths = "cliente")
    Page<Prestamo> findByEstado(EstadoPrestamo estado, Pageable pageable);

    /**
     * {@inheritDoc}
     */
    @Override
    @Query(value = """
            SELECT p FROM Prestamo p JOIN FETCH p.cliente c
            WHERE (:todos = true OR p.estado = :estado)
              AND (:nombre = '' OR LOWER(c.nombre) LIKE :nombre ESCAPE '\\')
              AND (:apellido = '' OR LOWER(c.apellido) LIKE :apellido ESCAPE '\\')
              AND (:documento = '' OR c.documento LIKE :documento ESCAPE '\\')
            ORDER BY CASE WHEN :porVencimiento = true THEN (
                         SELECT MIN(cu.fechaVencimiento) FROM Cuota cu
                         WHERE cu.prestamo = p
                           AND cu.estado IN (com.prestapp.domain.model.enums.EstadoCuota.PENDIENTE,
                                             com.prestapp.domain.model.enums.EstadoCuota.EN_MORA))
                     END ASC NULLS LAST,
                     p.createdAt DESC, p.id DESC
            """,
            countQuery = """
            SELECT COUNT(p) FROM Prestamo p JOIN p.cliente c
            WHERE (:todos = true OR p.estado = :estado)
              AND (:nombre = '' OR LOWER(c.nombre) LIKE :nombre ESCAPE '\\')
              AND (:apellido = '' OR LOWER(c.apellido) LIKE :apellido ESCAPE '\\')
              AND (:documento = '' OR c.documento LIKE :documento ESCAPE '\\')
            """)
    Page<Prestamo> buscar(@Param("todos") boolean todosLosEstados, @Param("estado") EstadoPrestamo estado,
                          @Param("nombre") String nombrePatron, @Param("apellido") String apellidoPatron,
                          @Param("documento") String documentoPatron,
                          @Param("porVencimiento") boolean porVencimiento, Pageable pageable);

    /**
     * {@inheritDoc}
     */
    @Override
    @EntityGraph(attributePaths = "cliente")
    List<Prestamo> findByClienteIdAndEstado(Long clienteId, EstadoPrestamo estado);

    /**
     * {@inheritDoc}
     */
    @Override
    @EntityGraph(attributePaths = "cliente")
    List<Prestamo> findByClienteId(Long clienteId);

    /**
     * {@inheritDoc}
     */
    @Override
    @EntityGraph(attributePaths = "cliente")
    List<Prestamo> findByClienteIdAndEstadoIn(Long clienteId, Collection<EstadoPrestamo> estados);

    /**
     * {@inheritDoc}
     */
    @Override
    @Query("SELECT p FROM Prestamo p WHERE p.estado = :estado")
    List<Prestamo> findAllByEstado(@Param("estado") EstadoPrestamo estado);

    /**
     * {@inheritDoc}
     */
    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Prestamo p WHERE p.id = :id")
    Optional<Prestamo> findByIdParaActualizar(@Param("id") Long id);

    /**
     * Por id, con consulta y no con {@code EntityManager.find}: la búsqueda por id de Hibernate no aplica el
     * filtro por prestamista ({@code @TenantId}), las consultas sí.
     */
    @Override
    @Query("SELECT p FROM Prestamo p WHERE p.id = :id")
    Optional<Prestamo> findById(@Param("id") Long id);
}
