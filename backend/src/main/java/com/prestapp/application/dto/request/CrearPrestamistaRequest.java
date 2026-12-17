package com.prestapp.application.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Alta de un prestamista (SUPERADMIN): su nombre, su subdominio y el mail de su admin.
 */
@Getter
@Setter
public class CrearPrestamistaRequest {

    /** Nombre del prestamista (también su nombre visible inicial en los mails). */
    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre admite hasta 100 caracteres")
    @Pattern(regexp = "[^\\r\\n]*", message = "El nombre no puede tener saltos de línea")
    private String nombre;

    /** Subdominio: minúsculas, números y guiones; empieza y termina con letra o número. */
    @NotBlank(message = "El slug es obligatorio")
    @Size(min = 3, max = 50, message = "El slug tiene que tener entre 3 y 50 caracteres")
    @Pattern(regexp = "[a-z0-9](?:[a-z0-9-]*[a-z0-9])?",
            message = "El slug solo admite minúsculas, números y guiones, y no puede empezar ni terminar con guion")
    private String slug;

    /** Nombre de la persona responsable (opcional): se usa en el saludo del mail de bienvenida. */
    @Size(max = 100, message = "El nombre del responsable admite hasta 100 caracteres")
    @Pattern(regexp = "[^\\r\\n]*", message = "El nombre del responsable no puede tener saltos de línea")
    private String nombreResponsable;

    /** Mail del admin: es su usuario y adonde le llega la contraseña temporal. */
    @NotBlank(message = "El mail del admin es obligatorio")
    @Email(message = "El mail del admin no es válido")
    @Size(max = 50, message = "El mail del admin admite hasta 50 caracteres")
    private String emailAdmin;
}
