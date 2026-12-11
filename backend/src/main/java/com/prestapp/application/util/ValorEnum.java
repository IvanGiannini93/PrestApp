package com.prestapp.application.util;

import com.prestapp.application.exception.BusinessException;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Convierte texto recibido por la API (parámetros, campos de request) en un enum,
 * con un error 400 en español si el valor no existe.
 */
public final class ValorEnum {

    private ValorEnum() {
    }

    /**
     * Convierte {@code valor} en una constante de {@code tipo}, sin distinguir mayúsculas.
     *
     * @param tipo  enum destino
     * @param valor texto recibido
     * @param campo nombre del campo o parámetro, para el mensaje de error
     * @param <E>   tipo del enum
     * @return la constante
     * @throws BusinessException si el valor está vacío o no corresponde a ninguna constante
     */
    public static <E extends Enum<E>> E parsear(Class<E> tipo, String valor, String campo) {
        if (valor != null && !valor.isBlank()) {
            String normalizado = valor.trim().toUpperCase(Locale.ROOT);
            for (E constante : tipo.getEnumConstants()) {
                if (constante.name().equals(normalizado)) {
                    return constante;
                }
            }
        }
        String validos = Arrays.stream(tipo.getEnumConstants()).map(Enum::name).collect(Collectors.joining(", "));
        throw new BusinessException("Valor inválido para '" + campo + "': '" + valor + "'. Valores válidos: " + validos);
    }
}
