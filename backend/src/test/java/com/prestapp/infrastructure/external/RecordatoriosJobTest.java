package com.prestapp.infrastructure.external;

import com.fasterxml.jackson.databind.JsonNode;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * El job de recordatorios manda el mail de las cuotas que vencen mañana, con los datos del cliente
 * (préstamo y cliente se traen con la cuota, sin una consulta extra por cada una).
 */
@IntegrationTest
class RecordatoriosJobTest {

    @Autowired
    private NotificationScheduler scheduler;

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
        jdbcTemplate.update("DELETE FROM shedlock WHERE name = 'enviarRecordatorios'");
        when(emailService.sendEmail(anyString(), anyString(), anyString())).thenReturn(true);

        scheduler.enviarRecordatorios();

        verify(emailService).sendEmail(eq(email), anyString(), contains("Test"));
    }
}
