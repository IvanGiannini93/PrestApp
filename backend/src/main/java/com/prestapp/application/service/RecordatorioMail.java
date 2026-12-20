package com.prestapp.application.service;

import com.prestapp.application.port.Mail;
import com.prestapp.domain.model.Cliente;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.Prestamo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.prestapp.application.util.Formatos.fecha;
import static com.prestapp.application.util.Formatos.moneda;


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
                + "Te recordamos que el " + fecha(cuota.getFechaVencimiento())
                + " vence la cuota " + cuota.getNumeroCuota() + " de " + prestamo.getPlazo() + " de tu préstamo.\n\n"
                + montoDeLaCuota(cuota)
                + "- Saldo pendiente del préstamo: " + moneda(prestamo.getSaldoRestante()) + "\n\n"
                + "Podés ver el detalle en " + enlace + "\n\n"
                + "Si ya la pagaste, no tenés que hacer nada.";
    }

    /** El monto de la cuota o, si ya pagó una parte, lo que le falta. */
    private static String montoDeLaCuota(Cuota cuota) {
        if (cuota.getMontoPagado().signum() == 0) {
            return "- Monto de la cuota: " + moneda(cuota.getMonto()) + "\n";
        }
        return "- Te falta pagar de la cuota: " + moneda(cuota.saldo()) + " (de " + moneda(cuota.getMonto()) + ")\n";
    }
}
