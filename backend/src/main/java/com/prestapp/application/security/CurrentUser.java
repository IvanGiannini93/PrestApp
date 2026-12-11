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
     * @return cliente asociado al usuario (null para el admin)
     */
    Long clienteId();
}
