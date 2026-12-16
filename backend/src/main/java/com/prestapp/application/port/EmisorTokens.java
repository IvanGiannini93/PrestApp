package com.prestapp.application.port;

import com.prestapp.domain.model.enums.Rol;

/**
 * Emisión del token de sesión. La implementación ({@code infrastructure.security.JwtTokenProvider}) decide el
 * formato (JWT), la firma y la duración según el rol.
 */
public interface EmisorTokens {

    /**
     * @param username            usuario
     * @param rol                 rol
     * @param prestamistaId       prestamista del usuario (null solo para SUPERADMIN)
     * @param clienteId           cliente asociado (null para el admin)
     * @param debeCambiarPassword si la sesión queda limitada a cambiar la contraseña
     * @param credencialesVersion versión de credenciales del usuario (un cambio de contraseña invalida tokens viejos)
     * @return token firmado
     */
    String emitir(String username, Rol rol, Long prestamistaId, Long clienteId, boolean debeCambiarPassword,
                  int credencialesVersion);
}
