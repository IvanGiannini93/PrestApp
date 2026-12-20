package com.prestapp.application.dto.response;

/**
 * Cómo contactar al prestamista y cómo pagarle, para su cliente.
 *
 * @param nombre    nombre visible del prestamista
 * @param telefono  teléfono de contacto ({@code null} si no lo cargó)
 * @param aliasPago alias o CBU/CVU para transferirle ({@code null} si no lo cargó)
 */
public record ContactoPrestamistaResponse(String nombre, String telefono, String aliasPago) {
}
