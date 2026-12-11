package com.prestapp.application.exception;

/**
 * Excepción para un login rechazado (credenciales inválidas o cuenta bloqueada).
 * <p>
 * Se traduce a HTTP 401 con un mensaje único, para no revelar si el usuario existe
 * ni si la cuenta está bloqueada.
 * </p>
 */
public class AuthenticationFailedException extends RuntimeException {

    /** Mensaje único para cualquier login rechazado. */
    public static final String MENSAJE =
            "Usuario o contraseña incorrectos. Si fallaste varias veces, esperá unos minutos e intentá de nuevo.";

    /**
     * Crea la excepción con el mensaje único de login rechazado.
     */
    public AuthenticationFailedException() {
        super(MENSAJE);
    }
}
