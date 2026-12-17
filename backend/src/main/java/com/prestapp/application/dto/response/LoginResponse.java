package com.prestapp.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * DTO de respuesta de login exitoso.
 * <p>
 * Contiene el token JWT y la información del rol del usuario autenticado.
 * </p>
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginResponse {

    /** Token JWT para autenticación en requests posteriores. */
    private String token;

    /** Rol del usuario autenticado (ADMIN o CLIENTE). */
    private String rol;

    /** Nombre de usuario autenticado. */
    private String username;

    /** Nombre para mostrar (responsable del cliente o "Admin"). */
    private String displayName;

    /** Si es true, el front tiene que pedir el cambio de contraseña antes de cualquier otra pantalla. */
    private boolean debeCambiarPassword;

    /** Nombre visible del prestamista del usuario (de su configuración); {@code null} para el superadmin. */
    private String prestamista;
}
