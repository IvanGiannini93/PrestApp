package com.prestapp.infrastructure.persistence;

import com.prestapp.domain.model.Pago;
import com.prestapp.domain.repository.PagoRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Implementación JPA de {@link PagoRepository}.
 */
@Repository
public interface JpaPagoRepository extends JpaRepository<Pago, Long>, PagoRepository {

    /**
     * {@inheritDoc}
     */
    @Override
    @Query("SELECT p.cuota.id FROM Pago p WHERE p.id = :pagoId")
    Optional<Long> findCuotaIdByPagoId(@Param("pagoId") Long pagoId);

    /**
     * {@inheritDoc}
     */
    @Override
    @Query("SELECT p FROM Pago p JOIN FETCH p.cuota c WHERE c.prestamo.id = :prestamoId ORDER BY p.createdAt DESC, p.id DESC")
    List<Pago> findByPrestamoId(@Param("prestamoId") Long prestamoId);

    /**
     * {@inheritDoc}
     */
    @Override
    @Query("SELECT p FROM Pago p JOIN FETCH p.cuota c JOIN FETCH c.prestamo "
            + "WHERE p.anulado = false AND p.fechaPago BETWEEN :desde AND :hasta")
    List<Pago> findVigentesEntre(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);
}
