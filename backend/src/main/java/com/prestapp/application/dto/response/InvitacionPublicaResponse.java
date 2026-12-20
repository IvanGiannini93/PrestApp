package com.prestapp.application.dto.response;

import java.time.LocalDateTime;

/**
 * Lo que muestra (o guarda una app) al abrir una invitación: el prestamista y el usuario que va a quedar habilitado.
 *
 * @param prestamistaSlug   slug del prestamista (una app lo guarda para los próximos ingresos)
 * @param prestamistaNombre nombre visible del prestamista
 * @param username          usuario del cliente (su email o, si no tiene, su documento)
 * @param nombre            nombre del cliente, para el saludo
 * @param expiraEn          vencimiento de la invitación (UTC)
 */
public record InvitacionPublicaResponse(String prestamistaSlug, String prestamistaNombre, String username,
                                        String nombre, LocalDateTime expiraEn) {
}
