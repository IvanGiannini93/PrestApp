package com.prestapp.domain.model.enums;

/**
 * Medio con el que se cobró una cuota.
 */
public enum MedioPago {
    /** Efectivo. */
    EFECTIVO,
    /** Transferencia bancaria o billetera virtual. */
    TRANSFERENCIA,
    /** Otro medio. */
    OTRO,
    /** Pagos anteriores al registro de pagos: no se sabe el medio. No se elige al pagar. */
    NO_REGISTRADO,
    /** Cuotas que ya se habían cobrado antes de cargar el préstamo en la app (préstamo en curso). No se elige al pagar. */
    CARGA_INICIAL
}
