package com.prestapp.domain.model.enums;

/**
 * En qué punto está el acceso de un cliente al portal.
 */
public enum AccesoCliente {

    /** Nunca se le mandó ni generó una invitación (por ejemplo, un cliente sin email). */
    SIN_INVITAR,

    /** Se lo invitó (mail de acceso o enlace), pero todavía no entró. */
    INVITADO,

    /** Ya entró al portal alguna vez. */
    YA_ENTRO
}
