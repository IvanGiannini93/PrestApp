package com.prestapp.infrastructure.external;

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

/**
 * Reintentos y envío después del commit.
 */
class EmailServiceTest {

    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final EmailService service =
            new EmailService(mailSender, new SyncTaskExecutor(), "PrestApp <no-reply@test>", 3, 0);

    @AfterEach
    void limpiarTransaccion() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void reintentaYSaleEnElTercerIntento() {
        doThrow(new MailSendException("caído")).doThrow(new MailSendException("caído")).doNothing()
                .when(mailSender).send(any(SimpleMailMessage.class));

        assertThat(service.sendEmail("a@test.com", "asunto", "cuerpo")).isTrue();
        verify(mailSender, times(3)).send(any(SimpleMailMessage.class));
    }

    @Test
    void despuesDeAgotarLosIntentosDevuelveFalseSinLanzar() {
        doThrow(new MailSendException("caído")).when(mailSender).send(any(SimpleMailMessage.class));

        assertThat(service.sendEmail("a@test.com", "asunto", "cuerpo")).isFalse();
        verify(mailSender, times(3)).send(any(SimpleMailMessage.class));
    }

    @Test
    void sinTransaccionSaleEnseguida() {
        doNothing().when(mailSender).send(any(SimpleMailMessage.class));

        service.enviarDespuesDelCommit("a@test.com", "asunto", "cuerpo");

        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void conTransaccionSaleRecienDespuesDelCommit() {
        TransactionSynchronizationManager.initSynchronization();

        service.enviarDespuesDelCommit("a@test.com", "asunto", "cuerpo");
        verify(mailSender, never()).send(any(SimpleMailMessage.class));

        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void siLaTransaccionHaceRollbackNoSale() {
        TransactionSynchronizationManager.initSynchronization();

        service.enviarDespuesDelCommit("a@test.com", "asunto", "cuerpo");
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(s -> s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }
}
