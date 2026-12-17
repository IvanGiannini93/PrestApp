package com.prestapp.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.TenantId;

import java.time.LocalDateTime;

/**
 * Invitación de un cliente a su primer ingreso por enlace o QR. Guarda solo el hash del token; sirve una vez y vence.
 */
@Entity
@Table(name = "invitaciones")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Invitacion implements PerteneceAPrestamista {

    /** Identificador. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Prestamista del cliente. */
    @TenantId
    @Column(name = "prestamista_id", nullable = false)
    private Long prestamistaId;

    /** Cliente invitado. */
    @Column(name = "cliente_id", nullable = false)
    private Long clienteId;

    /** SHA-256 (hex) del token del enlace. */
    @Column(name = "token_hash", nullable = false, length = 64, unique = true)
    private String tokenHash;

    /** Vencimiento. */
    @Column(name = "expira_en", nullable = false)
    private LocalDateTime expiraEn;

    /** Cuándo se usó; {@code null} si todavía no. */
    @Column(name = "usada_en")
    private LocalDateTime usadaEn;

    /** Fecha de creación. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Fecha de creación antes de persistir. */
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    /**
     * @param ahora momento de la consulta
     * @return si todavía se puede usar (no usada y no vencida)
     */
    public boolean vigente(LocalDateTime ahora) {
        return usadaEn == null && ahora.isBefore(expiraEn);
    }
}
