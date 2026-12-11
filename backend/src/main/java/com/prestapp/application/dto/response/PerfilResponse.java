package com.prestapp.application.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

/**
 * Perfil del usuario logueado. Los datos del cliente vienen solo si el usuario es un cliente
 * (los campos nulos no se envían).
 *
 * @param username    usuario (email)
 * @param rol         ADMIN o CLIENTE
 * @param createdAt   alta del usuario
 * @param nombre      nombre (persona física)
 * @param apellido    apellido (persona física)
 * @param razonSocial razón social (empresa)
 * @param responsable responsable (empresa)
 * @param documento   DNI o CUIT
 * @param telefono    teléfono
 * @param email       email del cliente
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PerfilResponse(
        String username,
        String rol,
        LocalDateTime createdAt,
        String nombre,
        String apellido,
        String razonSocial,
        String responsable,
        String documento,
        String telefono,
        String email) {
}
