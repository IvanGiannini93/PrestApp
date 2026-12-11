package com.prestapp.application.exception;

/**
 * La operación choca con el estado actual del recurso (por ejemplo, pagar una cuota ya pagada).
 * <p>
 * Se traduce a una respuesta HTTP 409 (Conflict).
 * </p>
 */
public class ConflictException extends RuntimeException {

    /**
     * Crea una excepción con mensaje descriptivo.
     *
     * @param message descripción del conflicto
     */
    public ConflictException(String message) {
        super(message);
    }
}
