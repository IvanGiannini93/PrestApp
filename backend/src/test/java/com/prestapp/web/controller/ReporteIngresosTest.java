package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestTokens;
import com.prestapp.domain.model.Pago;
import com.prestapp.domain.repository.PagoRepository;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Los reportes de ingresos salen de los pagos registrados, sin importar el estado del préstamo.
 * <p>
 * La base es compartida entre tests: se comparan diferencias (antes / después), no valores absolutos.
 * </p>
 */
@IntegrationTest
class ReporteIngresosTest {

    /** En /ganancias-mensuales el último elemento es el mes actual y el anterior, el mes pasado. */
    private static final int MES_ANTERIOR = 4;
    private static final int MES_ACTUAL = 5;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestTokens tokens;

    @Autowired
    private TestDatos datos;

    @Autowired
    private PagoRepository pagoRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmailService emailService;

    @Test
    void completarUnPrestamoNoCambiaElIngresoDeLosMesesAnteriores() throws Exception {
        BigDecimal brutoAntes = ganancias().at("/" + MES_ANTERIOR + "/bruto").decimalValue();
        BigDecimal netoAntes = ganancias().at("/" + MES_ANTERIOR + "/neto").decimalValue();

        // Préstamo de 1000 al 10 %: 2 cuotas de 550 (50 de interés cada una).
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 2);
        long pagoId = datos.pagar(prestamo.at("/cuotas/0/id").asLong()).get("id").asLong();
        Pago pago = pagoRepository.findById(pagoId).orElseThrow();
        pago.setFechaPago(LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")).minusMonths(1).withDayOfMonth(1));
        pagoRepository.save(pago);

        JsonNode conPagoAnterior = ganancias();
        assertThat(conPagoAnterior.at("/" + MES_ANTERIOR + "/bruto").decimalValue())
                .isEqualByComparingTo(brutoAntes.add(new BigDecimal("550")));
        assertThat(conPagoAnterior.at("/" + MES_ANTERIOR + "/neto").decimalValue())
                .isEqualByComparingTo(netoAntes.add(new BigDecimal("50")));
        BigDecimal brutoActual = conPagoAnterior.at("/" + MES_ACTUAL + "/bruto").decimalValue();

        datos.pagar(prestamo.at("/cuotas/1/id").asLong());
        assertThat(datos.prestamo(prestamo.get("id").asLong()).get("estado").asText()).isEqualTo("COMPLETADO");

        JsonNode despues = ganancias();
        assertThat(despues.at("/" + MES_ANTERIOR + "/bruto").decimalValue())
                .isEqualByComparingTo(brutoAntes.add(new BigDecimal("550")));
        assertThat(despues.at("/" + MES_ACTUAL + "/bruto").decimalValue())
                .isEqualByComparingTo(brutoActual.add(new BigDecimal("550")));
    }

    @Test
    void losPagosAnuladosNoCuentanComoCobrados() throws Exception {
        BigDecimal cobradoAntes = cobradoUltimaSemana();
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 2);
        long pagoId = datos.pagar(prestamo.at("/cuotas/0/id").asLong()).get("id").asLong();
        assertThat(cobradoUltimaSemana()).isEqualByComparingTo(cobradoAntes.add(new BigDecimal("550")));

        mockMvc.perform(post("/api/v1/pagos/{id}/anular", pagoId)
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"error de carga\"}"))
                .andExpect(status().isOk());

        assertThat(cobradoUltimaSemana()).isEqualByComparingTo(cobradoAntes);
    }

    private JsonNode ganancias() throws Exception {
        return leer("/api/v1/reportes/ganancias-mensuales");
    }

    private BigDecimal cobradoUltimaSemana() throws Exception {
        JsonNode semanas = leer("/api/v1/reportes/cobros-semanal");
        return semanas.get(semanas.size() - 1).get("cobrado").decimalValue();
    }

    private JsonNode leer(String url) throws Exception {
        String respuesta = mockMvc.perform(get(url).header("Authorization", tokens.admin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("data");
    }
}
