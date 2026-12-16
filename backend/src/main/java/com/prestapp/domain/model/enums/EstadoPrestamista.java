package com.prestapp.domain.model.enums;

/**
 * Estado de un prestamista en la plataforma.
 */
public enum EstadoPrestamista {

    /** Puede operar: él y sus clientes entran a la app. */
    ACTIVO,

    /** Suspendido por la plataforma: nadie de ese prestamista entra; los datos se conservan. */
    SUSPENDIDO
}
