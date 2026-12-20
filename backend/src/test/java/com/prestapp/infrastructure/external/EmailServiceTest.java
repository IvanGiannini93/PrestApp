package com.prestapp.infrastructure.external;

import com.prestapp.application.port.Mail;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Reintentos y envío después del commit.
 */
class EmailServiceTest {

    private static final Mail MAIL = new Mail(null, "a@test.com", "asunto", "cuerpo");

    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final EmailService service =
            new EmailService(mailSender, new SyncTaskExecutor(), "PrestApp <no-reply@test>", "cuenta@test", 3, 0);

    @AfterEach
    void limpiarTransaccion() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void elRemitenteLlevaElNombreDelPrestamistaConLaDireccionDeLaCuentaSmtp() throws Exception {
        String from = service.remitente("Préstamos \"El Sol\" García");

        InternetAddress direccion = new InternetAddress(from, true);
        assertThat(direccion.getAddress()).isEqualTo("no-reply@test");
        assertThat(direccion.getPersonal()).isEqualTo("Préstamos \"El Sol\" García");
        assertThat(service.remitente(null)).isEqualTo("PrestApp <no-reply@test>");
    }

    @Test
    void conMailFromEnBlancoElRemitenteEsLaCuentaSmtp() throws Exception {
        EmailService sinFrom = new EmailService(mailSender, new SyncTaskExecutor(), "  ", "cuenta@test", 3, 0);

        InternetAddress direccion = new InternetAddress(sinFrom.remitente("Préstamos García"), true);
        assertThat(direccion.getAddress()).isEqualTo("cuenta@test");
        assertThat(direccion.getPersonal()).isEqualTo("Préstamos García");
        assertThat(sinFrom.remitente(null)).isEqualTo("PrestApp <cuenta@test>");
        assertThat(EmailService.remitentePorDefecto("", "")).isEmpty();
    }

    @Test
    void conVersionHtmlMandaUnMensajeConTextoYHtml() throws Exception {
        MimeMessage mensaje = new MimeMessage((Session) null);
        when(mailSender.createMimeMessage()).thenReturn(mensaje);

        assertThat(service.sendEmail(new Mail("Préstamos García", "a@test.com", "asunto", "cuerpo",
                "<p>cuerpo</p>"))).isTrue();

        verify(mailSender).send(mensaje);
        mensaje.saveChanges();
        java.io.ByteArrayOutputStream crudo = new java.io.ByteArrayOutputStream();
        mensaje.writeTo(crudo);
        assertThat(crudo.toString(java.nio.charset.StandardCharsets.UTF_8))
                .contains("text/plain", "text/html", "<p>cuerpo</p>");
        assertThat(((InternetAddress) mensaje.getFrom()[0]).getPersonal()).isEqualTo("Préstamos García");
    }

    @Test
    void reintentaYSaleEnElTercerIntento() {
        doThrow(new MailSendException("caído")).doThrow(new MailSendException("caído")).doNothing()
                .when(mailSender).send(any(SimpleMailMessage.class));

        assertThat(service.sendEmail(MAIL)).isTrue();
        verify(mailSender, times(3)).send(any(SimpleMailMessage.class));
    }

    @Test
    void despuesDeAgotarLosIntentosDevuelveFalseSinLanzar() {
        doThrow(new MailSendException("caído")).when(mailSender).send(any(SimpleMailMessage.class));

        assertThat(service.sendEmail(MAIL)).isFalse();
        verify(mailSender, times(3)).send(any(SimpleMailMessage.class));
    }

    @Test
    void sinTransaccionSaleEnseguida() {
        doNothing().when(mailSender).send(any(SimpleMailMessage.class));

        service.enviarDespuesDelCommit(MAIL);

        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void conTransaccionSaleRecienDespuesDelCommit() {
        TransactionSynchronizationManager.initSynchronization();

        service.enviarDespuesDelCommit(MAIL);
        verify(mailSender, never()).send(any(SimpleMailMessage.class));

        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void siLaTransaccionHaceRollbackNoSale() {
        TransactionSynchronizationManager.initSynchronization();

        service.enviarDespuesDelCommit(MAIL);
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(s -> s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }
}
