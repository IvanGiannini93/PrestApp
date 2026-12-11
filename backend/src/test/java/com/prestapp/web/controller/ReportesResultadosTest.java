package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestTokens;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Resultados de los reportes del dashboard (cobranza, próximas cuotas, contadores y neto de ganancias).
 * La base es compartida entre tests: se comparan diferencias (antes / después), no valores absolutos.
 */
@IntegrationTest
class ReportesResultadosTest {

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestTokens tokens;

    @Autowired
    private TestDatos datos;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmailService emailService;

    @Test
    void cobranzaSeparaPagadasVencidasYPendientes() throws Exception {
        JsonNode antes = leer("/api/v1/reportes/cobranza");

        // 1000 al 10 % en 3 cuotas: 366.66 + 366.66 + 366.68 = 1100. Una pagada, una vencida y una pendiente.
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 3);
        datos.pagar(prestamo.at("/cuotas/0/id").asLong());
        jdbcTemplate.update("UPDATE cuotas SET fecha_vencimiento = ? WHERE id = ?",
                LocalDate.now(ZONA).minusDays(1), prestamo.at("/cuotas/2/id").asLong());

        JsonNode despues = leer("/api/v1/reportes/cobranza");
        assertThat(delta(antes, despues, "cantidadPagadas")).isEqualByComparingTo("1");
        assertThat(delta(antes, despues, "montoPagadas")).isEqualByComparingTo("366.66");
        assertThat(delta(antes, despues, "cantidadVencidas")).isEqualByComparingTo("1");
        assertThat(delta(antes, despues, "montoVencidas")).isEqualByComparingTo("366.68");
        assertThat(delta(antes, despues, "cantidadPendientes")).isEqualByComparingTo("1");
        assertThat(delta(antes, despues, "montoPendientes")).isEqualByComparingTo("366.66");
        assertThat(delta(antes, despues, "montoTotal")).isEqualByComparingTo("1100");
    }

    @Test
    void cobranzaNoCuentaLosPrestamosCancelados() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 3);
        JsonNode antes = leer("/api/v1/reportes/cobranza");

        cancelar(prestamo.get("id").asLong());

        JsonNode despues = leer("/api/v1/reportes/cobranza");
        assertThat(delta(antes, despues, "montoTotal")).isEqualByComparingTo("-1100");
    }

    @Test
    void proximasCuotasOrdenadasConNombreDelCliente() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 3);
        long cuotaId = prestamo.at("/cuotas/0/id").asLong();
        LocalDate hoy = LocalDate.now(ZONA);
        jdbcTemplate.update("UPDATE cuotas SET fecha_vencimiento = ? WHERE id = ?", hoy, cuotaId);

        JsonNode proximas = leer("/api/v1/reportes/proximas-cuotas?limit=50");

        LocalDate anterior = hoy;
        JsonNode nuestra = null;
        for (JsonNode cuota : proximas) {
            LocalDate fecha = LocalDate.parse(cuota.get("fechaVencimiento").asText());
            assertThat(fecha).isAfterOrEqualTo(anterior);
            assertThat(cuota.get("estado").asText()).isNotEqualTo("PAGADA");
            anterior = fecha;
            if (cuota.get("cuotaId").asLong() == cuotaId) {
                nuestra = cuota;
            }
        }
        assertThat(nuestra).as("la cuota que vence hoy está entre las próximas").isNotNull();
        assertThat(nuestra.get("numeroCuota").asInt()).isEqualTo(1);
        assertThat(nuestra.get("monto").decimalValue()).isEqualByComparingTo("366.66");
        assertThat(nuestra.get("totalCuotas").asInt()).isEqualTo(3);
        assertThat(nuestra.get("frecuencia").asText()).isEqualTo("SEMANAL");
        // Persona física: nombre y apellido (antes salía la razón social, vacía).
        assertThat(nuestra.get("clienteNombre").asText()).isEqualTo("Test Datos");
    }

    @Test
    void contadoresPorEstadoTraenTodosLosEstados() throws Exception {
        JsonNode antes = leer("/api/v1/reportes/contadores-prestamos");
        assertThat(antes.fieldNames()).toIterable()
                .containsExactly("ACTIVO", "COMPLETADO", "EN_MORA", "CANCELADO");

        datos.crearPrestamo(1000, 10, 3);
        cancelar(datos.crearPrestamo(1000, 10, 3).get("id").asLong());

        JsonNode despues = leer("/api/v1/reportes/contadores-prestamos");
        assertThat(delta(antes, despues, "ACTIVO")).isEqualByComparingTo("1");
        assertThat(delta(antes, despues, "CANCELADO")).isEqualByComparingTo("1");
        assertThat(delta(antes, despues, "EN_MORA")).isEqualByComparingTo("0");
        assertThat(delta(antes, despues, "COMPLETADO")).isEqualByComparingTo("0");
    }

    @Test
    void elNetoSeRedondeaPagoPorPago() throws Exception {
        JsonNode antes = leer("/api/v1/reportes/ganancias-mensuales");

        // 1000 al 7 % en 3 cuotas: 356.66 + 356.66 + 356.68. Interés de cada pago: 23.33 + 23.33 + 23.33 = 69.99
        // (redondeando el total saldría 70.00).
        JsonNode prestamo = datos.crearPrestamo(1000, 7, 3);
        for (int i = 0; i < 3; i++) {
            datos.pagar(prestamo.at("/cuotas/" + i + "/id").asLong());
        }

        JsonNode despues = leer("/api/v1/reportes/ganancias-mensuales");
        assertThat(despues.at("/5/bruto").decimalValue().subtract(antes.at("/5/bruto").decimalValue()))
                .isEqualByComparingTo("1070");
        assertThat(despues.at("/5/neto").decimalValue().subtract(antes.at("/5/neto").decimalValue()))
                .isEqualByComparingTo("69.99");
    }

    private void cancelar(long prestamoId) throws Exception {
        mockMvc.perform(patch("/api/v1/prestamos/{id}/cancelar", prestamoId)
                        .header("Authorization", tokens.admin()))
                .andExpect(status().isOk());
    }

    private static BigDecimal delta(JsonNode antes, JsonNode despues, String campo) {
        return despues.get(campo).decimalValue().subtract(antes.get(campo).decimalValue());
    }

    private JsonNode leer(String url) throws Exception {
        String respuesta = mockMvc.perform(get(url).header("Authorization", tokens.admin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("data");
    }
}
