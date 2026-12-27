package com.prestapp.domain.model;

import com.prestapp.domain.model.enums.MedioPago;
import jakarta.persistence.*;
import org.hibernate.annotations.TenantId;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Pago de una cuota, con quién lo registró y, si se anuló, quién, cuándo y por qué.
 * <p>
 * Una cuota tiene a lo sumo un pago vigente (no anulado). No hay pagos parciales:
 * el monto es siempre el de la cuota.
 * </p>
 */
@Entity
@Table(name = "pagos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Pago implements PerteneceAPrestamista {

    /** Identificador único del pago. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Prestamista dueño del registro (multi-tenant). */
    @TenantId
    @Column(name = "prestamista_id", nullable = false)
    private Long prestamistaId;

    /** Cuota pagada. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cuota_id", nullable = false)
    private Cuota cuota;

    /** Monto cobrado (el de la cuota). */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    /** Fecha del cobro. */
    @Column(name = "fecha_pago", nullable = false)
    private LocalDate fechaPago;

    /** Medio de pago. */
    @Enumerated(EnumType.STRING)
    @Column(name = "medio_pago", nullable = false, length = 20)
    private MedioPago medioPago;

    /** Usuario que registró el pago. */
    @Column(name = "registrado_por", nullable = false, length = 100)
    private String registradoPor;

    /** Momento en que se registró. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Si el pago se anuló. */
    @Column(nullable = false)
    @Builder.Default
    private Boolean anulado = false;

    /** Motivo de la anulación. */
    @Column(name = "motivo_anulacion")
    private String motivoAnulacion;

    /** Usuario que anuló el pago. */
    @Column(name = "anulado_por", length = 100)
    private String anuladoPor;

    /** Momento de la anulación. */
    @Column(name = "anulado_at")
    private LocalDateTime anuladoAt;

    /**
     * Un pago nuevo (vigente) de una cuota, del mismo prestamista que la cuota.
     *
     * @param cuota         cuota que se paga
     * @param monto         monto pagado
     * @param fecha         fecha real del cobro
     * @param medio         medio de pago
     * @param registradoPor usuario que lo registra
     * @return pago sin guardar
     */
    public static Pago de(Cuota cuota, BigDecimal monto, LocalDate fecha, MedioPago medio, String registradoPor) {
        return Pago.builder()
                .prestamistaId(cuota.getPrestamistaId())
                .cuota(cuota)
                .monto(monto)
                .fechaPago(fecha)
                .medioPago(medio)
                .registradoPor(registradoPor)
                .build();
    }

    /**
     * Establece la fecha de creación antes de persistir.
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    /**
     * Anula el pago.
     *
     * @param motivo  motivo de la anulación
     * @param usuario usuario que anula
     */
    public void anular(String motivo, String usuario) {
        this.anulado = true;
        this.motivoAnulacion = motivo;
        this.anuladoPor = usuario;
        this.anuladoAt = LocalDateTime.now();
    }
}
