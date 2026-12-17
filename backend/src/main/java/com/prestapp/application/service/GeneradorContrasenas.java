package com.prestapp.application.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Secretos aleatorios para tipear desde un mail, con {@link SecureRandom} y sin caracteres ambiguos (0/O, 1/l/I):
 * contraseñas temporales y códigos de recuperación.
 */
@Component
public class GeneradorContrasenas {

    private static final String ALFABETO_CONTRASENA = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    /** Solo mayúsculas: el código se compara sin distinguirlas. */
    private static final String ALFABETO_CODIGO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    static final int LARGO = 12;
    static final int LARGO_CODIGO = 8;

    private final SecureRandom random = new SecureRandom();

    /**
     * Genera una contraseña temporal de {@value #LARGO} caracteres.
     *
     * @return contraseña en texto plano (mostrarla o enviarla una sola vez, nunca guardarla así)
     */
    public String generar() {
        return aleatorio(ALFABETO_CONTRASENA, LARGO);
    }

    /**
     * Genera un código de recuperación de contraseña de {@value #LARGO_CODIGO} caracteres en mayúsculas.
     *
     * @return código en texto plano (enviarlo una sola vez y guardar solo su hash)
     */
    public String codigoRecuperacion() {
        return aleatorio(ALFABETO_CODIGO, LARGO_CODIGO);
    }

    private String aleatorio(String alfabeto, int largo) {
        StringBuilder sb = new StringBuilder(largo);
        for (int i = 0; i < largo; i++) {
            sb.append(alfabeto.charAt(random.nextInt(alfabeto.length())));
        }
        return sb.toString();
    }
}
