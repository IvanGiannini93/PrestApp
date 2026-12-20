package com.prestapp.domain.model;

import com.prestapp.domain.model.enums.ColorMarca;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Configuración propia de un prestamista: reglas para dar préstamos, zona horaria ("hoy"), nombre visible, firma de
 * los mails y color de marca. Una fila por prestamista (su id es el del prestamista).
 */
@Entity
@Table(name = "configuracion_prestamista")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConfiguracionPrestamista implements PerteneceAPrestamista {

    @Id
    @Column(name = "prestamista_id")
    private Long prestamistaId;

    @Column(name = "monto_minimo", nullable = false, precision = 12, scale = 2)
    private BigDecimal montoMinimo;

    @Column(name = "monto_maximo", nullable = false, precision = 12, scale = 2)
    private BigDecimal montoMaximo;

    @Column(name = "tasa_minima", nullable = false, precision = 5, scale = 2)
    private BigDecimal tasaMinima;

    @Column(name = "tasa_maxima", nullable = false, precision = 5, scale = 2)
    private BigDecimal tasaMaxima;

    @Column(name = "plazo_minimo", nullable = false)
    private Integer plazoMinimo;

    @Column(name = "plazo_maximo", nullable = false)
    private Integer plazoMaximo;

    @Column(name = "dias_gracia_maximo", nullable = false)
    private Integer diasGraciaMaximo;

    @Column(name = "zona_horaria", nullable = false, length = 64)
    private String zonaHoraria;

    @Column(name = "nombre_visible", nullable = false, length = 100)
    private String nombreVisible;

    @Column(name = "firma_mails", nullable = false, length = 100)
    private String firmaMails;

    /** Teléfono para que los clientes le escriban o lo llamen (opcional). */
    @Column(name = "telefono_contacto", length = 30)
    private String telefonoContacto;

    /** Alias o CBU/CVU para transferirle (opcional). */
    @Column(name = "alias_pago", length = 100)
    private String aliasPago;

    @Enumerated(EnumType.STRING)
    @Column(name = "color_marca", nullable = false, length = 20)
    @Builder.Default
    private ColorMarca colorMarca = ColorMarca.VERDE;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    void alGuardar() {
        updatedAt = LocalDateTime.now();
    }
}
