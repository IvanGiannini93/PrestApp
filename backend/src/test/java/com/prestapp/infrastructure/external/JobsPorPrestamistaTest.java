package com.prestapp.infrastructure.external;

import com.prestapp.application.port.Mail;
import com.fasterxml.jackson.databind.JsonNode;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import com.prestapp.application.usecase.MoraUseCase;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.model.enums.EstadoPrestamista;
import com.prestapp.domain.repository.PrestamistaRepository;
import com.prestapp.infrastructure.tenant.PorCadaPrestamista;
import com.prestapp.infrastructure.tenant.PorCadaPrestamista.Resultado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Mora y recordatorios prestamista por prestamista: cada uno con su contexto y su "hoy", sin tocar a los demás; los
 * suspendidos no se procesan y el error de uno no corta al resto.
 */
@IntegrationTest
class JobsPorPrestamistaTest {

    private static final ZoneId BUENOS_AIRES = ZoneId.of("America/Argentina/Buenos_Aires");

    @MockBean
    private EmailService emailService;

    @Autowired
    private JobsPorPrestamista jobs;

    @Autowired
    private PorCadaPrestamista porCadaPrestamista;

    @Autowired
    private MoraUseCase moraUseCase;

    @Autowired
    private TestDatos datos;

    @Autowired
    private PrestamistaRepository prestamistaRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private Clock clock;

    /** Prestamista activo, otro activo y uno suspendido, cada uno con un préstamo de 3 cuotas. */
    private Caso a;
    private Caso b;
    private Caso suspendido;

    private record Caso(OtroPrestamista prestamista, long cuotaId, String email) {
    }

    @BeforeEach
    void tresPrestamistas() throws Exception {
        a = cargar();
        b = cargar();
        suspendido = cargar();
        Prestamista p = prestamistaRepository.findById(suspendido.prestamista().id()).orElseThrow();
        p.setEstado(EstadoPrestamista.SUSPENDIDO);
        prestamistaRepository.save(p);
        clearInvocations(emailService);
        when(emailService.sendEmail(any(Mail.class))).thenReturn(true);
    }

    @Test
    void laMoraMarcaLosVencidosDeCadaPrestamistaActivoYNoTocaAlSuspendido() {
        vencer(a, -1);
        vencer(b, -1);
        vencer(suspendido, -1);

        jobs.detectarMora();

        assertThat(estado(a)).isEqualTo("EN_MORA");
        assertThat(estado(b)).isEqualTo("EN_MORA");
        assertThat(estado(suspendido)).isEqualTo("PENDIENTE");
    }

    @Test
    void losRecordatoriosSalenUnaVezPorClienteYNoAlSuspendido() {
        vencer(a, 1);
        vencer(b, 1);
        vencer(suspendido, 1);

        jobs.enviarRecordatorios(todos -> true);

        verify(emailService, times(1)).sendEmail(argThat(mail -> a.email().equals(mail.destino())));
        verify(emailService, times(1)).sendEmail(argThat(mail -> b.email().equals(mail.destino())));
        verify(emailService, never()).sendEmail(argThat(mail -> suspendido.email().equals(mail.destino())));
    }

    @Test
    void elErrorDeUnPrestamistaNoCortaAlSiguiente() {
        vencer(a, -1);
        vencer(b, -1);

        Resultado resultado = porCadaPrestamista.ejecutar("Mora de prueba", todos -> true, prestamista -> {
            if (prestamista.getId() == a.prestamista().id()) {
                throw new IllegalStateException("falla simulada");
            }
            moraUseCase.actualizarMora(LocalDate.now(clock));
        });

        assertThat(resultado.fallidos()).isGreaterThanOrEqualTo(1);
        assertThat(estado(a)).isEqualTo("PENDIENTE");
        assertThat(estado(b)).isEqualTo("EN_MORA");
    }

    @Test
    void cadaPrestamistaSeProcesaConSuHoy() throws Exception {
        ZoneId kiritimati = ZoneId.of("Pacific/Kiritimati");
        mockMvc.perform(put("/api/v1/configuracion").header("Authorization", b.prestamista().token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"montoMinimo":1000,"montoMaximo":10000000,"tasaMinima":0.1,"tasaMaxima":100,"plazoMinimo":1,
                                 "plazoMaximo":365,"diasGraciaMaximo":30,"zonaHoraria":"Pacific/Kiritimati",
                                 "nombreVisible":"B","firmaMails":"B"}
                                """))
                .andExpect(status().isOk());

        Map<Long, ZoneId> zonas = new ConcurrentHashMap<>();
        porCadaPrestamista.ejecutar("Zonas", todos -> true,
                prestamista -> zonas.put(prestamista.getId(), clock.getZone()));

        assertThat(zonas.get(a.prestamista().id())).isEqualTo(BUENOS_AIRES);
        assertThat(zonas.get(b.prestamista().id())).isEqualTo(kiritimati);
        assertThat(zonas).doesNotContainKey(suspendido.prestamista().id());
    }

    private Caso cargar() throws Exception {
        OtroPrestamista prestamista = datos.nuevoPrestamista();
        JsonNode prestamo = datos.crearPrestamo(prestamista.token(), 1000, 10, 3);
        String email = jdbcTemplate.queryForObject("SELECT email FROM clientes WHERE id = ?", String.class,
                prestamo.get("clienteId").asLong());
        return new Caso(prestamista, prestamo.at("/cuotas/0/id").asLong(), email);
    }

    /** Mueve el vencimiento de la primera cuota a hoy + dias (en Buenos Aires). */
    private void vencer(Caso caso, int dias) {
        jdbcTemplate.update("UPDATE cuotas SET fecha_vencimiento = ? WHERE id = ?",
                LocalDate.now(BUENOS_AIRES).plusDays(dias), caso.cuotaId());
    }

    private String estado(Caso caso) {
        return jdbcTemplate.queryForObject("SELECT estado FROM cuotas WHERE id = ?", String.class, caso.cuotaId());
    }
}
