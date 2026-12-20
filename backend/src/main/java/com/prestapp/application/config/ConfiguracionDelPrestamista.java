package com.prestapp.application.config;

import com.prestapp.domain.model.enums.ColorMarca;

import java.time.ZoneId;

/**
 * Configuración vigente de un prestamista (inmutable, para cachear).
 *
 * @param reglas        reglas para dar préstamos
 * @param zona          zona horaria con la que se calcula su "hoy"
 * @param nombreVisible nombre con el que aparece (mails, login)
 * @param firma         firma de sus mails
 * @param color         color de marca
 */
public record ConfiguracionDelPrestamista(ReglasPrestamo reglas, ZoneId zona, String nombreVisible, String firma,
                                          ColorMarca color) {
}
