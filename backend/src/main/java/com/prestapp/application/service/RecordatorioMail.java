package com.prestapp.application.service;

import com.prestapp.application.port.Mail;
import com.prestapp.domain.model.Cliente;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.Prestamo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Arma el mail de recordatorio de una cuota que vence mañana, con el nombre, la firma y el enlace de su prestamista.
 * <p>
 * No menciona recargos: el sistema no calcula intereses punitorios.
 * </p>
 */
@Component
@RequiredArgsConstructor
public class RecordatorioMail {

    /** Asunto (sin el nombre del prestamista, que agrega {@link MailsDelPrestamista}). */
    public static final String ASUNTO = "Recordatorio de pago";

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale ES_AR = Locale.forLanguageTag("es-AR");

    private final MailsDelPrestamista mails;

    /**
     * Mail de recordatorio de la cuota.
     *
     * @param cuota cuota que vence (con su préstamo y cliente accesibles)
     * @return mail listo para enviar
     */
    public Mail mail(Cuota cuota) {
        long prestamistaId = cuota.getPrestamistaId();
        return mails.mail(prestamistaId, cuota.getPrestamo().getCliente().getEmail(), ASUNTO,
                texto(cuota, mails.enlace(prestamistaId, "/login")));
    }

    /**
     * Cuerpo del recordatorio, sin saludo final ni firma.
     *
     * @param cuota  cuota que vence (con su préstamo y cliente accesibles)
     * @param enlace enlace al portal del prestamista
     * @return texto del mail
     */
    public static String texto(Cuota cuota, String enlace) {
        Prestamo prestamo = cuota.getPrestamo();
        Cliente cliente = prestamo.getCliente();
        return "Hola " + cliente.getNombre() + ",\n\n"
                + "Te recordamos que el " + cuota.getFechaVencimiento().format(FECHA)
                + " vence la cuota " + cuota.getNumeroCuota() + " de " + prestamo.getPlazo() + " de tu préstamo.\n\n"
                + "- Monto de la cuota: " + moneda(cuota.getMonto()) + "\n"
                + "- Saldo pendiente del préstamo: " + moneda(prestamo.getSaldoRestante()) + "\n\n"
                + "Podés ver el detalle en " + enlace + "\n\n"
                + "Si ya la pagaste, no tenés que hacer nada.";
    }

    private static String moneda(BigDecimal monto) {
        DecimalFormat formato = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(ES_AR));
        return "$ " + formato.format(monto);
    }
}
