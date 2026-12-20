package com.prestapp.domain.repository;

import java.util.List;
import java.util.Collection;
import com.prestapp.domain.model.Invitacion;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Invitaciones de clientes.
 */
public interface InvitacionRepository {

    /**
     * @param invitacion invitación a guardar
     * @return la invitación guardada
     */
    Invitacion save(Invitacion invitacion);

    /**
     * @param tokenHash hash del token
     * @return la invitación, si existe (en el prestamista del contexto)
     */
    Optional<Invitacion> findByTokenHash(String tokenHash);

    /**
     * Marca la invitación como usada, solo si todavía no lo estaba: entre dos usos simultáneos gana uno.
     *
     * @param id    invitación
     * @param ahora momento del uso
     * @return 1 si la marcó; 0 si ya estaba usada
     */
    int marcarUsada(Long id, LocalDateTime ahora);

    /**
     * Deja sin efecto las invitaciones pendientes de un cliente (al generar una nueva).
     *
     * @param clienteId cliente
     * @param ahora     momento de la anulación
     * @return cuántas anuló
     */
    int anularPendientes(Long clienteId, LocalDateTime ahora);

    /**
     * @param clienteIds clientes
     * @return los que tienen alguna invitación (usada o no): ya se los invitó
     */
    List<Long> clientesInvitados(Collection<Long> clienteIds);
}
