package com.prestapp.domain.model;

import com.prestapp.domain.model.enums.EstadoCuota;
import com.prestapp.domain.model.enums.EstadoPrestamo;
import com.prestapp.domain.model.enums.FrecuenciaPago;
import jakarta.persistence.*;
import org.hibernate.annotations.TenantId;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidad que representa un préstamo otorgado a un cliente.
 * <p>
 * Un préstamo define las condiciones financieras (monto, interés, plazo,
 * frecuencia) y contiene las cuotas generadas automáticamente al momento
 * de su creación.
 * </p>
 */
@Entity
@Table(name = "prestamos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Prestamo implements PerteneceAPrestamista {

    /** Identificador único del préstamo. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Prestamista dueño del registro (multi-tenant). */
    @TenantId
    @Column(name = "prestamista_id", nullable = false)
    private Long prestamistaId;

    /** Cliente al que pertenece el préstamo. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    /** Monto del capital prestado. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    /** Tasa de interés aplicada al préstamo. */
    @Column(name = "tasa_interes", nullable = false, precision = 5, scale = 2)
    private BigDecimal tasaInteres;

    /** Plazo del préstamo en semanas. */
    @Column(nullable = false)
    private Integer plazo;

    /** Frecuencia de pago de las cuotas. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FrecuenciaPago frecuencia;

    /** Fecha de primer cobro del préstamo. */
    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    /** Días de gracia después de la fecha de cobro para considerar vencida. */
    @Column(name = "dias_gracia", nullable = false)
    @Builder.Default
    private Integer diasGracia = 0;

    /** Saldo restante por cobrar. */
    @Column(name = "saldo_restante", nullable = false, precision = 12, scale = 2)
    private BigDecimal saldoRestante;

    /** Estado actual del préstamo. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EstadoPrestamo estado = EstadoPrestamo.ACTIVO;

    /** Cuotas del préstamo. */
    @OneToMany(mappedBy = "prestamo", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @OrderBy("numeroCuota ASC")
    @Builder.Default
    private List<Cuota> cuotas = new ArrayList<>();

    /** Versión para bloqueo optimista. */
    @Version
    private Long version;

    /** Fecha de creación del registro. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Fecha de última actualización del registro. */
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Establece las fechas de auditoría antes de persistir.
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Actualiza la fecha de modificación antes de actualizar.
     */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Recalcula estado y saldo a partir de las cuotas. Es la única regla de estado del préstamo:
     * <ul>
     *   <li>CANCELADO no cambia (ni estado ni saldo).</li>
     *   <li>Saldo = suma de lo que falta de las cuotas impagas (PENDIENTE o EN_MORA), descontando los pagos parciales.</li>
     *   <li>Todas las cuotas PAGADA: COMPLETADO; alguna EN_MORA: EN_MORA; si no, ACTIVO.</li>
     * </ul>
     * Requiere las cuotas cargadas (llamar dentro de una transacción).
     */
    public void recalcularEstadoYSaldo() {
        if (estado == EstadoPrestamo.CANCELADO || cuotas == null || cuotas.isEmpty()) {
            return;
        }
        this.saldoRestante = cuotas.stream()
                .filter(Cuota::estaImpaga)
                .map(Cuota::saldo)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (cuotas.stream().allMatch(c -> c.getEstado() == EstadoCuota.PAGADA)) {
            this.estado = EstadoPrestamo.COMPLETADO;
        } else if (cuotas.stream().anyMatch(c -> c.getEstado() == EstadoCuota.EN_MORA)) {
            this.estado = EstadoPrestamo.EN_MORA;
        } else {
            this.estado = EstadoPrestamo.ACTIVO;
        }
    }
}
