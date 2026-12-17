package com.prestapp.application.config;

import java.time.ZoneId;

/**
 * Configuración vigente de un prestamista (inmutable, para cachear).
 *
 * @param reglas        reglas para dar préstamos
 * @param zona          zona horaria con la que se calcula su "hoy"
 * @param nombreVisible nombre con el que aparece (mails, login)
 * @param firma         firma de sus mails
 */
public record ConfiguracionDelPrestamista(ReglasPrestamo reglas, ZoneId zona, String nombreVisible, String firma) {
}
