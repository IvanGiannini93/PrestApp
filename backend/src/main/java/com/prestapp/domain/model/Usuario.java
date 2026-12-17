package com.prestapp.domain.model;

import com.prestapp.domain.model.enums.Rol;
import jakarta.persistence.*;
import org.hibernate.annotations.TenantId;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Entidad que representa un usuario del sistema.
 * <p>
 * Los usuarios pueden tener rol ADMIN (prestamista) o CLIENTE (prestatario).
 * Cada usuario CLIENTE está asociado a un registro de {@link Cliente}.
 * </p>
 */
@Entity
@Table(name = "usuarios",
        uniqueConstraints = @UniqueConstraint(name = "uk_usuarios_prestamista_username",
                columnNames = {"prestamista_id", "username"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario implements PerteneceAPrestamista {

    /** Identificador único del usuario. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Prestamista al que pertenece el usuario; vacío solo para el rol SUPERADMIN (plataforma). */
    @TenantId
    @Column(name = "prestamista_id")
    private Long prestamistaId;

    /** Nombre de usuario para autenticación (único por prestamista). */
    @Column(nullable = false, length = 100)
    private String username;

    /** Contraseña encriptada con BCrypt. */
    @Column(nullable = false)
    private String password;

    /** Rol del usuario en el sistema. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;

    /** ID del cliente asociado (solo para rol CLIENTE). */
    @Column(name = "cliente_id")
    private Long clienteId;

    /** Cantidad de intentos de login fallidos consecutivos. */
    @Column(name = "intentos_fallidos", nullable = false)
    @Builder.Default
    private Integer intentosFallidos = 0;

    /** Fecha y hora hasta la cual la cuenta está bloqueada. */
    @Column(name = "bloqueado_hasta")
    private LocalDateTime bloqueadoHasta;

    /** Hash (BCrypt) del código de recuperación de contraseña. */
    @Column(name = "reset_token")
    private String resetToken;

    /** Fecha de expiración del token de recuperación. */
    @Column(name = "reset_token_expiry")
    private LocalDateTime resetTokenExpiry;

    /** Intentos fallidos contra el código de recuperación vigente. */
    @Column(name = "reset_token_intentos", nullable = false)
    @Builder.Default
    private Integer resetTokenIntentos = 0;

    /** Si es true, el usuario tiene que cambiar la contraseña antes de usar el resto de la app. */
    @Column(name = "debe_cambiar_password", nullable = false)
    @Builder.Default
    private Boolean debeCambiarPassword = false;

    /** Versión de las credenciales: se incrementa con cada cambio de contraseña e invalida los JWT anteriores. */
    @Column(name = "credenciales_version", nullable = false)
    @Builder.Default
    private Integer credencialesVersion = 0;

    /** Último ingreso exitoso (para las métricas de la plataforma). */
    @Column(name = "ultimo_acceso")
    private LocalDateTime ultimoAcceso;

    /** Fecha de creación del registro. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Establece la fecha de creación antes de persistir.
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    /**
     * Reemplaza la contraseña e invalida los tokens emitidos con la anterior.
     *
     * @param passwordHash hash de la nueva contraseña
     */
    public void cambiarPassword(String passwordHash) {
        this.password = passwordHash;
        this.credencialesVersion = (credencialesVersion == null ? 0 : credencialesVersion) + 1;
    }

    /**
     * Contraseña elegida por el propio usuario (cambio, recuperación o invitación): no tiene que volver a cambiarla y
     * la cuenta queda desbloqueada.
     *
     * @param passwordHash hash de la contraseña elegida
     */
    public void fijarContrasenaElegida(String passwordHash) {
        cambiarPassword(passwordHash);
        this.debeCambiarPassword = false;
        desbloquear();
    }

    /**
     * Contraseña temporal generada por el sistema (alta o reenvío del acceso): hay que cambiarla al entrar.
     *
     * @param passwordHash hash de la contraseña temporal
     */
    public void fijarContrasenaTemporal(String passwordHash) {
        cambiarPassword(passwordHash);
        this.debeCambiarPassword = true;
    }

    /** Pone en cero los intentos fallidos de login y levanta el bloqueo. */
    public void desbloquear() {
        this.intentosFallidos = 0;
        this.bloqueadoHasta = null;
    }

    /** Descarta el código de recuperación vigente y sus intentos. */
    public void invalidarCodigoRecuperacion() {
        this.resetToken = null;
        this.resetTokenExpiry = null;
        this.resetTokenIntentos = 0;
    }

    /**
     * @param ahora momento actual (del reloj de la aplicación)
     * @return si la cuenta sigue bloqueada por intentos fallidos
     */
    public boolean estaBloqueado(LocalDateTime ahora) {
        return bloqueadoHasta != null && ahora.isBefore(bloqueadoHasta);
    }
}
