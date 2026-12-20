package com.prestapp.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Logo de un prestamista (PNG, JPEG o WebP). Una fila por prestamista (su id es el del prestamista), aparte de la
 * configuración para no cargar los bytes cada vez que se lee.
 */
@Entity
@Table(name = "logo_prestamista")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LogoPrestamista implements PerteneceAPrestamista {

    @Id
    @Column(name = "prestamista_id")
    private Long prestamistaId;

    @Column(name = "contenido", nullable = false)
    private byte[] contenido;

    /** Tipo MIME, deducido del contenido: image/png, image/jpeg o image/webp. */
    @Column(name = "tipo", nullable = false, length = 20)
    private String tipo;

    /** Cuándo se subió (lo pone el caso de uso con el reloj de la app): es la versión de la URL del logo. */
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
