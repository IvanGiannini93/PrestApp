package com.prestapp.application.service;

import com.prestapp.domain.model.Cliente;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.Prestamo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Arma el mail de recordatorio de una cuota que vence mañana.
 * <p>
 * No menciona recargos: el sistema no calcula intereses punitorios.
 * La firma se configura con {@code app.mail.firma} (variable {@code MAIL_FIRMA}).
 * </p>
 */
@Component
public class RecordatorioMail {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale ES_AR = Locale.forLanguageTag("es-AR");

    private final String firma;

    /**
     * @param firma nombre con el que se firman los mails
     */
    public RecordatorioMail(@Value("${app.mail.firma:PrestApp}") String firma) {
        this.firma = firma;
    }

    /**
     * Asunto del recordatorio.
     *
     * @return asunto
     */
    public String asunto() {
        return firma + " - Recordatorio de pago";
    }

    /**
     * Cuerpo del recordatorio.
     *
     * @param cuota cuota que vence (con su préstamo y cliente accesibles)
     * @return texto del mail
     */
    public String cuerpo(Cuota cuota) {
        Prestamo prestamo = cuota.getPrestamo();
        Cliente cliente = prestamo.getCliente();
        return "Hola " + cliente.getNombre() + ",\n\n"
                + "Te recordamos que el " + cuota.getFechaVencimiento().format(FECHA)
                + " vence la cuota " + cuota.getNumeroCuota() + " de " + prestamo.getPlazo() + " de tu préstamo.\n\n"
                + "- Monto de la cuota: " + moneda(cuota.getMonto()) + "\n"
                + "- Saldo pendiente del préstamo: " + moneda(prestamo.getSaldoRestante()) + "\n\n"
                + "Si ya la pagaste, no tenés que hacer nada.\n\n"
                + "Saludos,\n" + firma;
    }

    private static String moneda(BigDecimal monto) {
        DecimalFormat formato = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(ES_AR));
        return "$ " + formato.format(monto);
    }
}
