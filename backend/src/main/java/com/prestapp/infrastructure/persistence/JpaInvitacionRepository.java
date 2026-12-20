package com.prestapp.infrastructure.persistence;

import java.util.List;
import java.util.Collection;
import com.prestapp.domain.model.Invitacion;
import com.prestapp.domain.repository.InvitacionRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Implementación JPA del repositorio de invitaciones.
 */
@Repository
public interface JpaInvitacionRepository extends JpaRepository<Invitacion, Long>, InvitacionRepository {

    /**
     * Por id, con el filtro de prestamista (`EntityManager.find` no lo aplica).
     *
     * @param id invitación
     * @return la invitación, si es del prestamista vigente
     */
    @Override
    @Query("SELECT i FROM Invitacion i WHERE i.id = :id")
    Optional<Invitacion> findById(@Param("id") Long id);

    /**
     * {@inheritDoc}
     */
    @Override
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Invitacion i SET i.usadaEn = :ahora WHERE i.id = :id AND i.usadaEn IS NULL")
    int marcarUsada(@Param("id") Long id, @Param("ahora") LocalDateTime ahora);

    /**
     * {@inheritDoc}
     */
    @Override
    @Modifying(flushAutomatically = true)
    @Query("UPDATE Invitacion i SET i.usadaEn = :ahora WHERE i.clienteId = :clienteId AND i.usadaEn IS NULL")
    int anularPendientes(@Param("clienteId") Long clienteId, @Param("ahora") LocalDateTime ahora);

    /**
     * {@inheritDoc}
     */
    @Override
    @Query("SELECT DISTINCT i.clienteId FROM Invitacion i WHERE i.clienteId IN :clienteIds")
    List<Long> clientesInvitados(@Param("clienteIds") Collection<Long> clienteIds);
}
