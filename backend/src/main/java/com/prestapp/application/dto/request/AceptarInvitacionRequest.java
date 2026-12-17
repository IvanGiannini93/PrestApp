package com.prestapp.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Primer ingreso por invitación: la contraseña que elige el cliente.
 */
@Getter
@Setter
public class AceptarInvitacionRequest {

    /** Contraseña nueva. */
    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 6, max = 100, message = "La contraseña debe tener entre 6 y 100 caracteres")
    private String password;
}
