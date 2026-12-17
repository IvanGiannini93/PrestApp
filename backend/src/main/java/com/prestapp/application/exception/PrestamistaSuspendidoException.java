package com.prestapp.application.exception;

/**
 * El prestamista está suspendido: nadie entra (login) ni usa una sesión abierta. Se traduce a HTTP 403 con un
 * mensaje claro (el estado del prestamista es público, no revela nada de sus usuarios).
 */
public class PrestamistaSuspendidoException extends RuntimeException {

    /** Mensaje para el usuario. */
    public static final String MENSAJE =
            "El acceso a este prestamista está suspendido. Comunicate con el administrador.";

    /**
     * Crea la excepción con el mensaje para el usuario.
     */
    public PrestamistaSuspendidoException() {
        super(MENSAJE);
    }
}
