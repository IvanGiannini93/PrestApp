package com.prestapp.domain.model.enums;

/**
 * Orden del listado de préstamos.
 */
public enum OrdenPrestamos {

    /** Del más nuevo al más viejo (por defecto). */
    RECIENTES,

    /** Por la próxima cuota impaga (en mora o pendiente), la más cercana primero; los que no tienen, al final. */
    VENCIMIENTO
}
