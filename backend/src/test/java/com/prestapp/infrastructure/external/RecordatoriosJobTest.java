package com.prestapp.infrastructure.external;

import com.prestapp.application.port.Mail;
import com.fasterxml.jackson.databind.JsonNode;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * El job de recordatorios manda el mail de las cuotas que vencen mañana, con los datos del cliente
 * (préstamo y cliente se traen con la cuota, sin una consulta extra por cada una).
 */
@IntegrationTest
class RecordatoriosJobTest {

    @Autowired
    private JobsPorPrestamista jobs;

    @Autowired
    private TestDatos datos;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private EmailService emailService;

    @Test
    void mandaElRecordatorioDeUnaCuotaQueVenceManiana() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 3);
        long cuotaId = prestamo.at("/cuotas/0/id").asLong();
        LocalDate maniana = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")).plusDays(1);
        jdbcTemplate.update("UPDATE cuotas SET fecha_vencimiento = ? WHERE id = ?", maniana, cuotaId);
        String email = jdbcTemplate.queryForObject("SELECT email FROM clientes WHERE id = ?", String.class,
                prestamo.get("clienteId").asLong());
        when(emailService.sendEmail(any(Mail.class))).thenReturn(true);

        jobs.enviarRecordatorios(todos -> true);

        verify(emailService).sendEmail(argThat(mail -> email.equals(mail.destino()) && mail.cuerpo().contains("Test")));
    }
}
