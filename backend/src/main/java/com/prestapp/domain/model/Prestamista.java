package com.prestapp.domain.model;

import com.prestapp.domain.model.enums.EstadoPrestamista;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;

/**
 * Prestamista (tenant) de la plataforma.
 * <p>
 * Cada cliente, préstamo, cuota, pago y usuario pertenece a un prestamista ({@code prestamista_id}),
 * y un prestamista nunca ve los datos de otro.
 * </p>
 */
@Entity
@Table(name = "prestamistas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Prestamista {

    /**
     * Slug del prestamista que crea la migración V20 y al que se asignaron los datos existentes
     * (el admin de V5 incluido).
     */
    public static final String SLUG_INICIAL = "inicial";

    /** Subdominio del panel de la plataforma (SUPERADMIN): ningún prestamista puede tenerlo (V22). */
    public static final String SLUG_PLATAFORMA = "admin";

    /** Slugs que ningún prestamista puede tener (V22): el del panel y subdominios de infraestructura. */
    public static final Set<String> SLUGS_RESERVADOS = Set.of(SLUG_PLATAFORMA, "www", "api", "app", "mail");

    /**
     * Forma canónica de un slug recibido (subdominio, parámetro o formulario): sin espacios y en minúsculas.
     *
     * @param slug slug recibido
     * @return slug normalizado; vacío si no vino ninguno
     */
    public static String normalizarSlug(String slug) {
        return slug == null ? "" : slug.trim().toLowerCase(Locale.ROOT);
    }

    /** Identificador del prestamista. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nombre visible del negocio. */
    @Column(nullable = false, length = 150)
    private String nombre;

    /** Identificador corto y único, usado como subdominio (minúsculas, números y guiones). */
    @Column(nullable = false, unique = true, length = 50)
    private String slug;

    /** Si puede operar o está suspendido. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EstadoPrestamista estado = EstadoPrestamista.ACTIVO;

    /** Fecha de alta. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Establece la fecha de alta antes de persistir.
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
