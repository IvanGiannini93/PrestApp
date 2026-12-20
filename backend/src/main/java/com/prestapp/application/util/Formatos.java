package com.prestapp.application.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formatos de montos y fechas en los textos para personas (mails, mensajes de error), como los muestra el front:
 * {@code $ 1.234,50} y {@code 31/12/2026}.
 */
public final class Formatos {

    private static final Locale ES_AR = Locale.forLanguageTag("es-AR");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Formatos() {
    }

    /**
     * @param monto monto
     * @return el monto como {@code $ 1.234,50}
     */
    public static String moneda(BigDecimal monto) {
        DecimalFormat formato = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(ES_AR));
        return "$ " + formato.format(monto);
    }

    /**
     * @param fecha fecha
     * @return la fecha como {@code 31/12/2026}
     */
    public static String fecha(LocalDate fecha) {
        return fecha.format(FECHA);
    }
}
