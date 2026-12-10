package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestTokens;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.repository.CuotaRepository;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Registro de pagos con auditoría y anulación.
 */
@IntegrationTest
class PagoRegistroTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestTokens tokens;

    @Autowired
    private TestDatos datos;

    @Autowired
    private CuotaRepository cuotaRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmailService emailService;

    @Test
    void pagarRegistraElPagoConMedioUsuarioYMontoDeLaCuota() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 2);
        long cuotaId = prestamo.at("/cuotas/0/id").asLong();

        mockMvc.perform(post("/api/v1/cuotas/{id}/pagos", cuotaId)
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"medioPago\":\"transferencia\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.medioPago").value("TRANSFERENCIA"))
                .andExpect(jsonPath("$.data.registradoPor").value("admin-tests"))
                .andExpect(jsonPath("$.data.monto").value(550.0))
                .andExpect(jsonPath("$.data.anulado").value(false));

        JsonNode pagos = pagosDe(prestamo.get("id").asLong());
        assertThat(pagos).hasSize(1);
        assertThat(pagos.get(0).get("cuotaId").asLong()).isEqualTo(cuotaId);
    }

    @Test
    void anularRevierteCuotaSaldoYEstadoYNoSePuedeAnularDosVeces() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 2);
        long prestamoId = prestamo.get("id").asLong();
        datos.pagar(prestamo.at("/cuotas/0/id").asLong());
        long pagoId = datos.pagar(prestamo.at("/cuotas/1/id").asLong()).get("id").asLong();
        assertThat(datos.prestamo(prestamoId).get("estado").asText()).isEqualTo("COMPLETADO");

        mockMvc.perform(post("/api/v1/pagos/{id}/anular", pagoId)
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Cargado en el préstamo equivocado\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.anulado").value(true))
                .andExpect(jsonPath("$.data.motivoAnulacion").value("Cargado en el préstamo equivocado"))
                .andExpect(jsonPath("$.data.anuladoPor").value("admin-tests"));

        JsonNode despues = datos.prestamo(prestamoId);
        assertThat(despues.get("estado").asText()).isEqualTo("ACTIVO");
        assertThat(despues.get("saldoRestante").decimalValue()).isEqualByComparingTo(new BigDecimal("550.00"));
        JsonNode cuota2 = cuota(despues, prestamo.at("/cuotas/1/id").asLong());
        assertThat(cuota2.get("estado").asText()).isEqualTo("PENDIENTE");
        assertThat(cuota2.get("fechaPago").isNull()).isTrue();

        mockMvc.perform(post("/api/v1/pagos/{id}/anular", pagoId)
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"otra vez\"}"))
                .andExpect(status().isConflict());

        // La cuota se puede volver a pagar; el pago anulado queda en el historial.
        datos.pagar(prestamo.at("/cuotas/1/id").asLong());
        assertThat(pagosDe(prestamoId)).hasSize(3);
    }

    @Test
    void anularElPagoDeUnaCuotaVencidaLaDejaEnMora() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 2);
        long cuotaId = prestamo.at("/cuotas/0/id").asLong();
        long pagoId = datos.pagar(cuotaId).get("id").asLong();
        Cuota cuota = cuotaRepository.findById(cuotaId).orElseThrow();
        cuota.setFechaVencimiento(LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")).minusDays(3));
        cuotaRepository.save(cuota);

        mockMvc.perform(post("/api/v1/pagos/{id}/anular", pagoId)
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"No se acreditó\"}"))
                .andExpect(status().isOk());

        JsonNode despues = datos.prestamo(prestamo.get("id").asLong());
        JsonNode anulada = cuota(despues, cuotaId);
        assertThat(anulada.get("fechaVencimiento").asText()).as("vencimiento movido al pasado").isNotEqualTo(prestamo.at("/cuotas/0/fechaVencimiento").asText());
        assertThat(anulada.get("estado").asText()).isEqualTo("EN_MORA");
        assertThat(despues.get("estado").asText()).isEqualTo("EN_MORA");
    }

    @Test
    void validaMedioDePagoYMotivo() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 2);
        long cuotaId = prestamo.at("/cuotas/0/id").asLong();

        for (String medio : new String[]{"CHEQUE", "NO_REGISTRADO"}) {
            mockMvc.perform(post("/api/v1/cuotas/{id}/pagos", cuotaId)
                            .header("Authorization", tokens.admin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"medioPago\":\"" + medio + "\"}"))
                    .andExpect(status().isBadRequest());
        }

        long pagoId = datos.pagar(cuotaId).get("id").asLong();
        mockMvc.perform(post("/api/v1/pagos/{id}/anular", pagoId)
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"  \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unClienteNoPuedeAnularPagos() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 2);
        long pagoId = datos.pagar(prestamo.at("/cuotas/0/id").asLong()).get("id").asLong();

        mockMvc.perform(post("/api/v1/pagos/{id}/anular", pagoId)
                        .header("Authorization", tokens.cliente("cli-pagos@test.com", prestamo.get("clienteId").asLong()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"quiero no pagar\"}"))
                .andExpect(status().isForbidden());
    }

    private static JsonNode cuota(JsonNode prestamo, long cuotaId) {
        for (JsonNode c : prestamo.get("cuotas")) {
            if (c.get("id").asLong() == cuotaId) {
                return c;
            }
        }
        throw new AssertionError("El préstamo no tiene la cuota " + cuotaId);
    }

    private JsonNode pagosDe(long prestamoId) throws Exception {
        String respuesta = mockMvc.perform(get("/api/v1/prestamos/{id}/pagos", prestamoId)
                        .header("Authorization", tokens.admin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("data");
    }
}
