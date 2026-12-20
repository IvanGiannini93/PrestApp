package com.prestapp.infrastructure.persistence;

import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.enums.EstadoCuota;
import com.prestapp.domain.repository.AtrasoDePrestamo;
import com.prestapp.domain.repository.CuotaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Implementación JPA del repositorio de cuotas.
 * <p>
 * Extiende {@link JpaRepository} para operaciones CRUD estándar
 * e implementa {@link CuotaRepository} para cumplir con el contrato
 * definido en la capa de dominio.
 * </p>
 */
@Repository
public interface JpaCuotaRepository extends JpaRepository<Cuota, Long>, CuotaRepository {

    /**
     * {@inheritDoc}
     */
    @Override
    List<Cuota> findByPrestamoIdAndEstado(Long prestamoId, EstadoCuota estado);

    /**
     * {@inheritDoc}
     */
    @Override
    List<Cuota> findByPrestamoId(Long prestamoId);

    /**
     * {@inheritDoc}
     */
    @Override
    // El job de recordatorios lee préstamo y cliente de cada cuota: se traen en la misma consulta (sin N+1).
    @EntityGraph(attributePaths = {"prestamo", "prestamo.cliente"})
    List<Cuota> findByFechaVencimientoAndEstado(LocalDate fechaVencimiento, EstadoCuota estado);

    /**
     * {@inheritDoc}
     */
    @Override
    List<Cuota> findByFechaVencimientoBeforeAndEstado(LocalDate fecha, EstadoCuota estado);

    /**
     * {@inheritDoc}
     * <p>
     * Obtiene todas las cuotas de préstamos activos y en mora.
     * </p>
     */
    @Override
    @Query("""
            SELECT c FROM Cuota c JOIN FETCH c.prestamo p JOIN FETCH p.cliente
            WHERE p.estado IN (com.prestapp.domain.model.enums.EstadoPrestamo.ACTIVO, com.prestapp.domain.model.enums.EstadoPrestamo.EN_MORA)
              AND c.estado <> com.prestapp.domain.model.enums.EstadoCuota.PAGADA
              AND c.fechaVencimiento >= :desde
            ORDER BY c.fechaVencimiento, c.id
            """)
    List<Cuota> findProximasAVencer(@Param("desde") LocalDate desde, Pageable pageable);

    /**
     * {@inheritDoc}
     */
    @Override
    @Query(value = """
            SELECT new com.prestapp.domain.repository.AtrasoDePrestamo(
                   c.prestamo.id, MIN(c.fechaVencimiento), COUNT(c), SUM(c.monto - c.montoPagado))
            FROM Cuota c
            WHERE c.estado = com.prestapp.domain.model.enums.EstadoCuota.EN_MORA
              AND c.prestamo.estado IN (com.prestapp.domain.model.enums.EstadoPrestamo.ACTIVO,
                                        com.prestapp.domain.model.enums.EstadoPrestamo.EN_MORA)
            GROUP BY c.prestamo.id
            ORDER BY MIN(c.fechaVencimiento), c.prestamo.id
            """, countQuery = """
            SELECT COUNT(DISTINCT c.prestamo.id) FROM Cuota c
            WHERE c.estado = com.prestapp.domain.model.enums.EstadoCuota.EN_MORA
              AND c.prestamo.estado IN (com.prestapp.domain.model.enums.EstadoPrestamo.ACTIVO,
                                        com.prestapp.domain.model.enums.EstadoPrestamo.EN_MORA)
            """)
    Page<AtrasoDePrestamo> findAtrasos(Pageable pageable);

    /**
     * {@inheritDoc}
     */
    @Override
    @Query("""
            SELECT COALESCE(SUM(c.monto - c.montoPagado), 0) FROM Cuota c
            WHERE c.estado = com.prestapp.domain.model.enums.EstadoCuota.EN_MORA
              AND c.prestamo.estado IN (com.prestapp.domain.model.enums.EstadoPrestamo.ACTIVO,
                                        com.prestapp.domain.model.enums.EstadoPrestamo.EN_MORA)
            """)
    BigDecimal totalEnMora();

    /**
     * {@inheritDoc}
     */
    @Override
    @Query("""
            SELECT c FROM Cuota c JOIN FETCH c.prestamo p JOIN FETCH p.cliente
            WHERE c.estado = com.prestapp.domain.model.enums.EstadoCuota.EN_MORA AND p.id IN :prestamoIds
            ORDER BY c.fechaVencimiento, c.numeroCuota
            """)
    List<Cuota> findEnMoraDePrestamos(@Param("prestamoIds") Collection<Long> prestamoIds);

    /**
     * {@inheritDoc}
     */
    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cuota c WHERE c.id = :id")
    Optional<Cuota> findByIdParaActualizar(@Param("id") Long id);

    /**
     * {@inheritDoc}
     */
    @Override
    @Query("SELECT c.prestamo.id FROM Cuota c WHERE c.id = :cuotaId")
    Optional<Long> findPrestamoIdByCuotaId(@Param("cuotaId") Long cuotaId);

    /**
     * Por id, con consulta y no con {@code EntityManager.find}: la búsqueda por id de Hibernate no aplica el
     * filtro por prestamista ({@code @TenantId}), las consultas sí.
     */
    @Override
    @Query("SELECT c FROM Cuota c WHERE c.id = :id")
    Optional<Cuota> findById(@Param("id") Long id);
}
