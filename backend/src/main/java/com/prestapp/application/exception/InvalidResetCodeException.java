package com.prestapp.application.exception;

/**
 * Código de recuperación de contraseña rechazado (inválido, vencido, ya usado o con intentos agotados).
 * <p>
 * Siempre responde HTTP 400 con el mismo mensaje, para no dar pistas sobre la causa.
 * </p>
 */
public class InvalidResetCodeException extends RuntimeException {

    /** Mensaje único para cualquier código rechazado. */
    public static final String MENSAJE =
            "El código es inválido o venció. Pedí uno nuevo desde \"Olvidé mi contraseña\".";

    /**
     * Crea la excepción con el mensaje único.
     */
    public InvalidResetCodeException() {
        super(MENSAJE);
    }
}
