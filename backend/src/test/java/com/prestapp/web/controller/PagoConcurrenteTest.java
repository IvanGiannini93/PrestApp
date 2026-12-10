package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestTokens;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pagos simultáneos: el saldo se descuenta una sola vez por cuota.
 */
@IntegrationTest
class PagoConcurrenteTest {

    private static final String EFECTIVO = "{\"medioPago\":\"EFECTIVO\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestTokens tokens;

    @Autowired
    private TestDatos datos;

    @MockBean
    private EmailService emailService;

    @Test
    void dosPagosSimultaneosDeLaMismaCuotaUnoPasaYElOtroRecibe409() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 2);
        long cuotaId = prestamo.at("/cuotas/0/id").asLong();

        List<Integer> estados = pagarEnParalelo(cuotaId, cuotaId);

        assertThat(estados).containsExactlyInAnyOrder(201, 409);
        JsonNode despues = datos.prestamo(prestamo.get("id").asLong());
        assertThat(despues.get("saldoRestante").decimalValue()).isEqualByComparingTo(new BigDecimal("550.00"));
    }

    @Test
    void pagosSimultaneosDeCuotasDistintasSeDescuentanAmbos() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 2);

        List<Integer> estados = pagarEnParalelo(
                prestamo.at("/cuotas/0/id").asLong(), prestamo.at("/cuotas/1/id").asLong());

        assertThat(estados).containsExactly(201, 201);
        JsonNode despues = datos.prestamo(prestamo.get("id").asLong());
        assertThat(despues.get("saldoRestante").decimalValue()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(despues.get("estado").asText()).isEqualTo("COMPLETADO");
    }

    @Test
    void pagarUnaCuotaYaPagadaResponde409() throws Exception {
        long cuotaId = datos.crearPrestamo(1000, 10, 2).at("/cuotas/0/id").asLong();
        String admin = tokens.admin();

        mockMvc.perform(post("/api/v1/cuotas/{id}/pagos", cuotaId).header("Authorization", admin)
                            .contentType(MediaType.APPLICATION_JSON).content(EFECTIVO))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/cuotas/{id}/pagos", cuotaId).header("Authorization", admin)
                            .contentType(MediaType.APPLICATION_JSON).content(EFECTIVO))
                .andExpect(status().isConflict());
    }

    private List<Integer> pagarEnParalelo(long cuotaA, long cuotaB) throws Exception {
        String admin = tokens.admin();
        CountDownLatch largada = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Callable<Integer>> pagos = List.of(pago(cuotaA, admin, largada), pago(cuotaB, admin, largada));
            List<Future<Integer>> futuros = pagos.stream().map(pool::submit).toList();
            largada.countDown();
            return futuros.stream().map(f -> {
                try {
                    return f.get();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }).toList();
        } finally {
            pool.shutdown();
        }
    }

    private Callable<Integer> pago(long cuotaId, String admin, CountDownLatch largada) {
        return () -> {
            largada.await();
            return mockMvc.perform(post("/api/v1/cuotas/{id}/pagos", cuotaId).header("Authorization", admin)
                            .contentType(MediaType.APPLICATION_JSON).content(EFECTIVO))
                    .andReturn().getResponse().getStatus();
        };
    }
}
