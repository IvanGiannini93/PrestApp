package com.prestapp.application.dto.response;

import java.time.LocalDateTime;

/**
 * Invitación generada para un cliente: el enlace (para mandar o mostrar como QR) y su vencimiento.
 *
 * @param url      enlace de un solo uso ({@code https://<slug>.<dominio>/invitacion/<token>})
 * @param expiraEn vencimiento (UTC)
 */
public record InvitacionResponse(String url, LocalDateTime expiraEn) {
}
