package com.prestapp.application.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Genera contraseñas iniciales aleatorias con {@link SecureRandom}.
 */
@Component
public class GeneradorContrasenas {

    /** Sin caracteres ambiguos (0/O, 1/l/I) para que se puedan tipear desde el mail. */
    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    static final int LARGO = 12;

    private final SecureRandom random = new SecureRandom();

    /**
     * Genera una contraseña aleatoria de {@value #LARGO} caracteres.
     *
     * @return contraseña en texto plano (mostrarla o enviarla una sola vez, nunca guardarla así)
     */
    public String generar() {
        StringBuilder sb = new StringBuilder(LARGO);
        for (int i = 0; i < LARGO; i++) {
            sb.append(ALFABETO.charAt(random.nextInt(ALFABETO.length())));
        }
        return sb.toString();
    }
}
