package com.prestapp.application.security;

import com.prestapp.application.exception.BusinessException;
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
     * @return prestamista del usuario, para operaciones que solo tienen sentido dentro de uno (altas, reportes)
     * @throws BusinessException si el usuario no pertenece a ningún prestamista
     */
    default long prestamistaRequerido() {
        Long prestamistaId = prestamistaId();
        if (prestamistaId == null) {
            throw new BusinessException("El usuario actual no pertenece a ningún prestamista");
        }
        return prestamistaId;
    }

    /**
     * @return cliente asociado al usuario (null para el admin)
     */
    Long clienteId();
}
