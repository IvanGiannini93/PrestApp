package com.prestapp.application.dto.response;

/**
 * Datos públicos de un prestamista, para mostrar el login con su marca.
 *
 * @param slug   identificador (subdominio)
 * @param nombre nombre visible
 * @param estado ACTIVO o SUSPENDIDO
 * @param color  color de marca (VERDE, PETROLEO, AZUL, VIOLETA o GRAFITO)
 */
public record PrestamistaPublicoResponse(String slug, String nombre, String estado, String color) {
}
