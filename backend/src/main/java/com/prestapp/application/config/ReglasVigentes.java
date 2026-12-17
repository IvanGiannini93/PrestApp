package com.prestapp.application.config;

/**
 * Reglas para dar préstamos que valen en el pedido actual: las del prestamista del usuario.
 */
@FunctionalInterface
public interface ReglasVigentes {

    /**
     * @return reglas del prestamista actual
     */
    ReglasPrestamo actuales();
}
