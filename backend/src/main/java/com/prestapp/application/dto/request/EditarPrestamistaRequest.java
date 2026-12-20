package com.prestapp.application.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Edición de un prestamista (SUPERADMIN): nombre y mail de su admin. El slug no se cambia: es su subdominio y está en
 * los enlaces enviados.
 */
@Getter
@Setter
public class EditarPrestamistaRequest {

    /** Nombre del prestamista. */
    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre admite hasta 100 caracteres")
    @Pattern(regexp = "[^\\r\\n]*", message = "El nombre no puede tener saltos de línea")
    private String nombre;

    /** Mail de su admin; si cambia, el admin recibe ahí una contraseña temporal nueva. Null: no se toca. */
    @Email(message = "El mail del admin no es válido")
    @Size(max = 50, message = "El mail del admin admite hasta 50 caracteres")
    private String emailAdmin;
}
