package com.prestapp.application.security;

import com.prestapp.domain.model.enums.Rol;

/**
 * Usuario del request en curso, tomado del contexto de seguridad (JWT ya validado).
 * <p>
 * Es la única fuente del usuario para los use cases: el {@code clienteId} del portal sale de acá y nunca de
 * parámetros del request. Sin usuario autenticado, cada método lanza una excepción de autenticación (401).
 */
public interface CurrentUser {

    /**
     * @return username (email) del usuario autenticado
     */
    String username();

    /**
     * @return rol del usuario autenticado
     */
    Rol rol();

    /**
     * @return prestamista del usuario, firmado en el token; todos sus datos se leen y escriben dentro de ese
     *         prestamista (null solo para un usuario de la plataforma, SUPERADMIN)
     */
    Long prestamistaId();

    /**
     * @return cliente asociado al usuario (null para el admin)
     */
    Long clienteId();
}
