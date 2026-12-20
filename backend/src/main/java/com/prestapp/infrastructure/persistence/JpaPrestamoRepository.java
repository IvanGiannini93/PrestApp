package com.prestapp.infrastructure.persistence;

import com.prestapp.domain.model.Prestamo;
import com.prestapp.domain.model.enums.EstadoCuota;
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

    /** Letras con tilde (y ñ, ç) que la búsqueda iguala a su letra sin tilde, en el mismo orden que {@link #SIN_TILDE}. */
    String CON_TILDE = "ÁÀÄÂÉÈËÊÍÌÏÎÓÒÖÔÚÙÜÛÑÇáàäâéèëêíìïîóòöôúùüûñç";

    /** Reemplazos de {@link #CON_TILDE}. */
    String SIN_TILDE = "AAAAEEEEIIIIOOOOUUUUNCaaaaeeeeiiiioooouuuunc";

    /**
     * {@inheritDoc}
     */
    @Override
    default Page<Prestamo> buscar(boolean todosLosEstados, EstadoPrestamo estado, String patron, String digitos,
                                  boolean porVencimiento, Pageable pageable) {
        return buscar(todosLosEstados, estado, patron, digitos, CON_TILDE, SIN_TILDE, EstadoCuota.IMPAGAS,
                porVencimiento, pageable);
    }

    /**
     * Búsqueda de {@link #buscar(boolean, EstadoPrestamo, String, String, boolean, Pageable)} con las tablas de
     * tildes y los estados impagos como parámetros (JPQL no admite constantes de Java).
     */
    @Query(value = """
            SELECT p FROM Prestamo p JOIN FETCH p.cliente c
            WHERE (:todos = true OR p.estado = :estado)
              AND (:patron = ''
                   OR LOWER(FUNCTION('translate', CONCAT(COALESCE(c.nombre, ''), ' ', COALESCE(c.apellido, ''), ' ',
                                                       COALESCE(c.razonSocial, ''), ' ', c.documento),
                                     :conTilde, :sinTilde)) LIKE :patron ESCAPE '\\'
                   OR (:digitos <> '' AND c.documento LIKE :digitos ESCAPE '\\'))
            ORDER BY CASE WHEN :porVencimiento = true THEN (
                         SELECT MIN(cu.fechaVencimiento) FROM Cuota cu
                         WHERE cu.prestamo = p AND cu.estado IN :impagas)
                     END ASC NULLS LAST,
                     p.createdAt DESC, p.id DESC
            """,
            countQuery = """
            SELECT COUNT(p) FROM Prestamo p JOIN p.cliente c
            WHERE (:todos = true OR p.estado = :estado)
              AND (:patron = ''
                   OR LOWER(FUNCTION('translate', CONCAT(COALESCE(c.nombre, ''), ' ', COALESCE(c.apellido, ''), ' ',
                                                       COALESCE(c.razonSocial, '')),
                                     :conTilde, :sinTilde)) LIKE :patron ESCAPE '\\'
                   OR (:digitos <> '' AND c.documento LIKE :digitos ESCAPE '\\'))
            """)
    Page<Prestamo> buscar(@Param("todos") boolean todosLosEstados, @Param("estado") EstadoPrestamo estado,
                          @Param("patron") String patron, @Param("digitos") String digitos,
                          @Param("conTilde") String conTilde, @Param("sinTilde") String sinTilde,
                          @Param("impagas") Collection<EstadoCuota> impagas,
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
