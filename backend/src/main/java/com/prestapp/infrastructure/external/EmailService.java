package com.prestapp.infrastructure.external;

import com.prestapp.application.port.EnvioMail;
import com.prestapp.application.port.Mail;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

/**
 * Envío de emails con reintentos acotados.
 * <ul>
 *   <li>{@link #sendEmail}: sincrónico. Para los jobs, que necesitan saber si cada mail salió.</li>
 *   <li>{@link #enviarDespuesDelCommit}: asincrónico y recién cuando confirma la transacción en curso.
 *       Para los mails de un request (acceso, recuperación): el request no espera al SMTP, y si la
 *       transacción hace rollback el mail no sale (nunca se manda una contraseña que no quedó guardada).</li>
 * </ul>
 * Nunca lanza excepciones: un mail que falla se loguea y no corta lo demás.
 */
@Service
@Slf4j
public class EmailService implements EnvioMail {

    private final JavaMailSender mailSender;
    private final TaskExecutor mailExecutor;
    private final String remitente;
    private final int intentos;
    private final long esperaInicialMs;

    /**
     * @param mailSender      cliente SMTP
     * @param mailExecutor    pool de envíos asincrónicos
     * @param remitente       remitente ({@code app.mail.from}); vacío (ej. {@code MAIL_FROM} definida en blanco por
     *                        docker compose): {@code PrestApp <cuentaSmtp>}
     * @param cuentaSmtp      cuenta del servidor SMTP ({@code spring.mail.username}); sin ella y sin remitente, lo pone el servidor
     * @param intentos        intentos por mail, incluido el primero ({@code app.mail.intentos})
     * @param esperaInicialMs espera antes del segundo intento; se duplica en cada reintento ({@code app.mail.espera-inicial-ms})
     */
    public EmailService(JavaMailSender mailSender,
                        @Qualifier("mailExecutor") TaskExecutor mailExecutor,
                        @Value("${app.mail.from:}") String remitente,
                        @Value("${spring.mail.username:}") String cuentaSmtp,
                        @Value("${app.mail.intentos:3}") int intentos,
                        @Value("${app.mail.espera-inicial-ms:2000}") long esperaInicialMs) {
        this.mailSender = mailSender;
        this.mailExecutor = mailExecutor;
        this.remitente = remitentePorDefecto(remitente, cuentaSmtp);
        this.intentos = Math.max(1, intentos);
        this.esperaInicialMs = esperaInicialMs;
    }

    /**
     * Remitente configurado o, si está en blanco, la cuenta SMTP con el nombre de la plataforma. Un {@code MAIL_FROM}
     * vacío llega como valor (no como ausente), así que el default de {@code application.yml} no alcanza.
     */
    static String remitentePorDefecto(String remitente, String cuentaSmtp) {
        if (StringUtils.hasText(remitente)) {
            return remitente.trim();
        }
        return StringUtils.hasText(cuentaSmtp) ? "PrestApp <" + cuentaSmtp.trim() + ">" : "";
    }

    /**
     * Envía un email y espera el resultado, reintentando si falla.
     *
     * @param mail mail a enviar
     * @return true si se envió en alguno de los intentos
     */
    public boolean sendEmail(Mail mail) {
        String to = mail.destino();
        long espera = esperaInicialMs;
        for (int intento = 1; intento <= intentos; intento++) {
            try {
                enviar(mail);
                log.info("Email enviado a {} (intento {})", to, intento);
                return true;
            } catch (Exception e) {
                log.warn("Falló el envío a {} (intento {} de {}): {}", to, intento, intentos, e.getMessage());
            }
            if (intento < intentos && !esperar(espera)) {
                break;
            }
            espera *= 2;
        }
        log.error("No se pudo enviar el email a {} después de {} intentos", to, intentos);
        return false;
    }

    /**
     * Un envío: con versión HTML, un mensaje MIME con las dos versiones (texto y HTML); si no, solo texto.
     */
    private void enviar(Mail mail) throws MessagingException {
        String from = remitente(mail.remitente());
        if (mail.html() == null) {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(mail.destino());
            message.setSubject(mail.asunto());
            message.setText(mail.cuerpo());
            if (StringUtils.hasText(from)) {
                message.setFrom(from);
            }
            mailSender.send(message);
            return;
        }
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
        helper.setTo(mail.destino());
        helper.setSubject(mail.asunto());
        helper.setText(mail.cuerpo(), mail.html());
        if (StringUtils.hasText(from)) {
            helper.setFrom(from);
        }
        mailSender.send(message);
    }

    /**
     * Programa el envío de un email en segundo plano. Si hay una transacción en curso, sale cuando confirma
     * (y no sale si hace rollback); si no, sale enseguida.
     *
     * @param mail mail a enviar
     */
    @Override
    public void enviarDespuesDelCommit(Mail mail) {
        Runnable programar = () -> mailExecutor.execute(() -> sendEmail(mail));
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    programar.run();
                }
            });
        } else {
            programar.run();
        }
    }

    /**
     * Remitente del mail: la dirección de {@code app.mail.from} con el nombre visible pedido (ej.
     * {@code "Préstamos García" <cuenta@smtp>}). Sin nombre, o si {@code app.mail.from} no es una dirección, queda
     * {@code app.mail.from} tal cual.
     */
    String remitente(String nombre) {
        if (!StringUtils.hasText(nombre) || !StringUtils.hasText(remitente)) {
            return remitente;
        }
        try {
            InternetAddress configurado = new InternetAddress(remitente, false);
            return new InternetAddress(configurado.getAddress(), nombre.trim(), "UTF-8").toString();
        } catch (AddressException | UnsupportedEncodingException e) {
            log.warn("app.mail.from no es una dirección válida: se usa tal cual");
            return remitente;
        }
    }

    private static boolean esperar(long ms) {
        if (ms <= 0) {
            return true;
        }
        try {
            Thread.sleep(ms);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
