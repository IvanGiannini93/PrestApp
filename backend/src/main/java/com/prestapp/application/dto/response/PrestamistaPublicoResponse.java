package com.prestapp.application.dto.response;

/**
 * Marca y estado de un prestamista: la usan el login (sin sesión), el panel y el portal.
 *
 * @param slug   identificador (subdominio)
 * @param nombre nombre visible
 * @param estado ACTIVO o SUSPENDIDO
 * @param color  color de marca (VERDE, PETROLEO, AZUL, VIOLETA o GRAFITO)
 * @param logo   URL relativa del logo (con su versión), o {@code null} si no tiene
 */
public record PrestamistaPublicoResponse(String slug, String nombre, String estado, String color, String logo) {
}
