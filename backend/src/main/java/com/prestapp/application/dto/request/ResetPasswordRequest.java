package com.prestapp.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO de solicitud para resetear la contraseña con token.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResetPasswordRequest {

    /** Usuario que pidió la recuperación. */
    @NotBlank(message = "El usuario es obligatorio")
    private String username;

    /** Código de recuperación enviado por email. */
    @NotBlank(message = "El código es obligatorio")
    private String token;

    /** Nueva contraseña (mínimo 6 caracteres). */
    @NotBlank(message = "La nueva contraseña es obligatoria")
    @Size(min = 6, message = "La nueva contraseña debe tener al menos 6 caracteres")
    private String newPassword;

    /**
     * Slug del prestamista, para clientes sin subdominio (app mobile). Opcional: en la web sale del subdominio; si
     * vienen los dos, tienen que coincidir.
     */
    private String prestamista;
}
