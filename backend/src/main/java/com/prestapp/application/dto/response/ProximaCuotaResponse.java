package com.prestapp.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO de respuesta para las próximas cuotas a cobrar.
 * Incluye datos del cliente y del préstamo para el dashboard del admin.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProximaCuotaResponse {

    /** ID de la cuota. */
    private Long cuotaId;

    /** Préstamo de la cuota (para abrir el cobro sin buscarlo). */
    private Long prestamoId;

    /** Cliente del préstamo. */
    private Long clienteId;

    /** Nombre del cliente (el mismo que en el resto de la app). */
    private String clienteNombre;

    /** Documento del cliente. */
    private String clienteDocumento;

    /** Teléfono del cliente. */
    private String clienteTelefono;

    /** Número de cuota. */
    private Integer numeroCuota;

    /** Monto de la cuota. */
    private BigDecimal monto;

    /** Lo que falta pagar de la cuota (menos que el monto si tuvo pagos parciales). */
    private BigDecimal saldo;

    /** Fecha de vencimiento. */
    private LocalDate fechaVencimiento;

    /** Estado de la cuota. */
    private String estado;

    /** Frecuencia del préstamo. */
    private String frecuencia;

    /** Total de cuotas del préstamo. */
    private Integer totalCuotas;
}
