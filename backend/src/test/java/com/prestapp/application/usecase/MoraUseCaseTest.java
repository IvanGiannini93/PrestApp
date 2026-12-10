package com.prestapp.application.usecase;

import com.fasterxml.jackson.databind.JsonNode;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.Prestamo;
import com.prestapp.domain.repository.CuotaRepository;
import com.prestapp.domain.repository.PrestamoRepository;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Job de mora / recálculo del arranque sobre la base real.
 */
@IntegrationTest
class MoraUseCaseTest {

    @Autowired
    private MoraUseCase moraUseCase;

    @Autowired
    private TestDatos datos;

    @Autowired
    private CuotaRepository cuotaRepository;

    @Autowired
    private PrestamoRepository prestamoRepository;

    @MockBean
    private EmailService emailService;

    @Test
    void marcaLaCuotaVencidaEnMoraYCorrigeEstadoYSaldoDelPrestamo() throws Exception {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires"));
        JsonNode creado = datos.crearPrestamo(1000, 10, 2);
        long prestamoId = creado.get("id").asLong();

        Cuota primera = cuotaRepository.findById(creado.at("/cuotas/0/id").asLong()).orElseThrow();
        primera.setFechaVencimiento(hoy.minusDays(2));
        cuotaRepository.save(primera);
        Prestamo prestamo = prestamoRepository.findById(prestamoId).orElseThrow();
        prestamo.setSaldoRestante(new BigDecimal("12345"));
        prestamoRepository.save(prestamo);

        int cambiados = moraUseCase.actualizarMora(hoy);

        assertThat(cambiados).isPositive();
        JsonNode despues = datos.prestamo(prestamoId);
        assertThat(despues.get("estado").asText()).isEqualTo("EN_MORA");
        assertThat(despues.get("saldoRestante").decimalValue()).isEqualByComparingTo("1100");
        assertThat(despues.at("/cuotas/0/numeroCuota").asInt()).isEqualTo(1);
        assertThat(despues.at("/cuotas/0/estado").asText()).isEqualTo("EN_MORA");
        assertThat(despues.at("/cuotas/1/estado").asText()).isEqualTo("PENDIENTE");
    }
}
