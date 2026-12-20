package com.prestapp.domain.model.enums;

/**
 * Color de marca que puede elegir un prestamista. Son los de {@code coloresDeMarca} del front
 * ({@code frontend/src/theme/tokens.js}): todos AA con texto blanco y distintos de los colores de estado.
 */
public enum ColorMarca {

    /** Verde (el de PrestApp, por defecto). */
    VERDE("#217A4B"),

    /** Verde petróleo. */
    PETROLEO("#0F766E"),

    /** Azul. */
    AZUL("#1D4ED8"),

    /** Violeta. */
    VIOLETA("#6D28D9"),

    /** Gris grafito. */
    GRAFITO("#334155");

    private final String hex;

    ColorMarca(String hex) {
        this.hex = hex;
    }

    /**
     * @return el color en hexadecimal (ej. {@code #217A4B}), el mismo {@code marca} del front; para los mails
     */
    public String hex() {
        return hex;
    }
}
