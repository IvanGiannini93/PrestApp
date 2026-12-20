package com.prestapp.domain.model;

import com.prestapp.domain.model.enums.EstadoCuota;
import jakarta.persistence.*;
import org.hibernate.annotations.TenantId;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entidad que representa una cuota individual de un préstamo.
 * <p>
 * Cada cuota tiene un monto fijo, una fecha de vencimiento y un estado
 * que indica si fue pagada, está pendiente o se encuentra en mora.
 * </p>
 */
@Entity
@Table(name = "cuotas",
        uniqueConstraints = @UniqueConstraint(name = "uq_cuotas_prestamo_numero", columnNames = {"prestamo_id", "numero_cuota"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cuota implements PerteneceAPrestamista {

    /** Identificador único de la cuota. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Prestamista dueño del registro (multi-tenant). */
    @TenantId
    @Column(name = "prestamista_id", nullable = false)
    private Long prestamistaId;

    /** Préstamo al que pertenece la cuota. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prestamo_id", nullable = false)
    private Prestamo prestamo;

    /** Número secuencial de la cuota dentro del préstamo. */
    @Column(name = "numero_cuota", nullable = false)
    private Integer numeroCuota;

    /** Monto a pagar en esta cuota. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    /** Cuánto se pagó de la cuota: la suma de sus pagos vigentes. Lo que falta es {@link #saldo()}. */
    @Column(name = "monto_pagado", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal montoPagado = BigDecimal.ZERO;

    /** Fecha en la que vence el pago de esta cuota. */
    @Column(name = "fecha_vencimiento", nullable = false)
    private LocalDate fechaVencimiento;

    /** Fecha real del pago que la completó (null si no está pagada entera). */
    @Column(name = "fecha_pago")
    private LocalDate fechaPago;

    /** Estado actual de la cuota. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EstadoCuota estado = EstadoCuota.PENDIENTE;

    /** Versión para bloqueo optimista. */
    @Version
    private Long version;

    /** Fecha de creación del registro. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Establece la fecha de creación antes de persistir.
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    /**
     * Indica si la cuota todavía se debe (PENDIENTE o EN_MORA).
     *
     * @return true si está impaga
     */
    public boolean estaImpaga() {
        return EstadoCuota.IMPAGAS.contains(estado);
    }

    /**
     * Lo que falta pagar de la cuota (monto menos lo pagado).
     *
     * @return saldo de la cuota; cero si está pagada entera
     */
    public BigDecimal saldo() {
        return monto.subtract(montoPagado);
    }

    /**
     * Suma un pago a la cuota. Si con él se completa, queda PAGADA con la fecha real de ese pago (aunque estuviera en
     * mora: si se pagó antes del vencimiento, se pagó a tiempo). Si no, sigue PENDIENTE o EN_MORA con su saldo.
     * Las validaciones (monto positivo y no mayor que el saldo, fecha permitida) son del caso de uso.
     *
     * @param pago  monto pagado
     * @param fecha fecha real del pago
     */
    public void sumarPago(BigDecimal pago, LocalDate fecha) {
        montoPagado = montoPagado.add(pago);
        if (saldo().signum() == 0) {
            estado = EstadoCuota.PAGADA;
            fechaPago = fecha;
        }
    }

    /**
     * Resta un pago anulado. Si la cuota estaba PAGADA, vuelve a PENDIENTE (o a EN_MORA si ya venció a {@code hoy}).
     *
     * @param pago monto del pago anulado
     * @param hoy  fecha de referencia para la mora
     */
    public void restarPago(BigDecimal pago, LocalDate hoy) {
        montoPagado = montoPagado.subtract(pago);
        if (estado == EstadoCuota.PAGADA) {
            estado = EstadoCuota.PENDIENTE;
            fechaPago = null;
        }
        marcarEnMoraSiVencio(hoy);
    }

    /**
     * Pasa la cuota a EN_MORA si está PENDIENTE y su vencimiento es anterior a {@code hoy}.
     *
     * @param hoy fecha de referencia (zona America/Argentina/Buenos_Aires)
     * @return true si la cuota pasó a EN_MORA
     */
    public boolean marcarEnMoraSiVencio(LocalDate hoy) {
        if (estado == EstadoCuota.PENDIENTE && fechaVencimiento.isBefore(hoy)) {
            estado = EstadoCuota.EN_MORA;
            return true;
        }
        return false;
    }
}
