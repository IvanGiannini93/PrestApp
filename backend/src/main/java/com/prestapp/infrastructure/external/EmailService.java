package com.prestapp.infrastructure.external;

import com.prestapp.application.port.EnvioMail;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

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
     * @param remitente       remitente ({@code app.mail.from}); vacío: lo pone el servidor SMTP
     * @param intentos        intentos por mail, incluido el primero ({@code app.mail.intentos})
     * @param esperaInicialMs espera antes del segundo intento; se duplica en cada reintento ({@code app.mail.espera-inicial-ms})
     */
    public EmailService(JavaMailSender mailSender,
                        @Qualifier("mailExecutor") TaskExecutor mailExecutor,
                        @Value("${app.mail.from}") String remitente,
                        @Value("${app.mail.intentos:3}") int intentos,
                        @Value("${app.mail.espera-inicial-ms:2000}") long esperaInicialMs) {
        this.mailSender = mailSender;
        this.mailExecutor = mailExecutor;
        this.remitente = remitente;
        this.intentos = Math.max(1, intentos);
        this.esperaInicialMs = esperaInicialMs;
    }

    /**
     * Envía un email y espera el resultado, reintentando si falla.
     *
     * @param to      dirección de destino
     * @param subject asunto del email
     * @param body    cuerpo del mensaje
     * @return true si se envió en alguno de los intentos
     */
    public boolean sendEmail(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        if (StringUtils.hasText(remitente)) {
            message.setFrom(remitente);
        }

        long espera = esperaInicialMs;
        for (int intento = 1; intento <= intentos; intento++) {
            try {
                mailSender.send(message);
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
     * Programa el envío de un email en segundo plano. Si hay una transacción en curso, sale cuando confirma
     * (y no sale si hace rollback); si no, sale enseguida.
     *
     * @param to      dirección de destino
     * @param subject asunto del email
     * @param body    cuerpo del mensaje
     */
    @Override
    public void enviarDespuesDelCommit(String to, String subject, String body) {
        Runnable programar = () -> mailExecutor.execute(() -> sendEmail(to, subject, body));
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
