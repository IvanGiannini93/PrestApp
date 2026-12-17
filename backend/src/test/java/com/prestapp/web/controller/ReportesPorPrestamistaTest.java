package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import com.prestapp.domain.model.enums.EstadoPrestamo;
import com.prestapp.domain.repository.ReporteRepository;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Los reportes (SQL propio) de un prestamista solo suman sus datos. Cada test usa un prestamista nuevo, así que sus
 * valores son exactos aunque la base sea compartida; el inicial tiene datos de otros tests.
 */
@IntegrationTest
class ReportesPorPrestamistaTest {

    @MockBean
    private EmailService emailService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TestDatos datos;

    @Autowired
    private ReporteRepository reporteRepository;

    private OtroPrestamista b;

    @BeforeEach
    void prestamistaNuevoYDatosEnElInicial() throws Exception {
        b = datos.nuevoPrestamista();
        // Datos del prestamista inicial que no tienen que aparecer en los reportes de B.
        JsonNode prestamoInicial = datos.crearPrestamo(5000, 20, 2);
        datos.pagar(prestamoInicial.at("/cuotas/0/id").asLong());
    }

    @Test
    void unPrestamistaSinDatosVeTodoEnCeroAunqueOtroTengaDatos() throws Exception {
        JsonNode cobranza = leer("/api/v1/reportes/cobranza");
        assertThat(cobranza.get("montoTotal").decimalValue()).isZero();
        assertThat(cobranza.get("cantidadPagadas").asInt()).isZero();

        leer("/api/v1/reportes/contadores-prestamos").forEach(cantidad -> assertThat(cantidad.asLong()).isZero());
        assertThat(sumar(leer("/api/v1/reportes/cobros-semanal?weeks=4"), "cobrado")).isZero();
        assertThat(sumar(leer("/api/v1/reportes/cobros-semanal?weeks=4"), "esperado")).isZero();
        assertThat(sumar(leer("/api/v1/reportes/ganancias-mensuales"), "bruto")).isZero();
        assertThat(leer("/api/v1/reportes/proximas-cuotas?limit=50")).isEmpty();
    }

    @Test
    void losReportesSumanSoloLosDatosDelPrestamista() throws Exception {
        // 1000 al 10 % en 3 cuotas: 366.66 + 366.66 + 366.68 = 1100; se paga la primera.
        JsonNode prestamo = datos.crearPrestamo(b.token(), 1000, 10, 3);
        datos.pagar(b.token(), prestamo.at("/cuotas/0/id").asLong());

        JsonNode cobranza = leer("/api/v1/reportes/cobranza");
        assertThat(cobranza.get("montoTotal").decimalValue()).isEqualByComparingTo("1100");
        assertThat(cobranza.get("cantidadPagadas").asInt()).isEqualTo(1);
        assertThat(cobranza.get("montoPagadas").decimalValue()).isEqualByComparingTo("366.66");
        assertThat(cobranza.get("cantidadPendientes").asInt()).isEqualTo(2);

        JsonNode contadores = leer("/api/v1/reportes/contadores-prestamos");
        assertThat(contadores.get("ACTIVO").asLong()).isEqualTo(1);
        assertThat(contadores.get("COMPLETADO").asLong() + contadores.get("EN_MORA").asLong()
                + contadores.get("CANCELADO").asLong()).isZero();

        assertThat(sumar(leer("/api/v1/reportes/cobros-semanal?weeks=4"), "cobrado")).isEqualByComparingTo("366.66");

        JsonNode ganancias = leer("/api/v1/reportes/ganancias-mensuales");
        assertThat(sumar(ganancias, "bruto")).isEqualByComparingTo("366.66");
        // Interés del pago: 366.66 × 10 / 110 = 33.33.
        assertThat(sumar(ganancias, "neto")).isEqualByComparingTo("33.33");

        JsonNode proximas = leer("/api/v1/reportes/proximas-cuotas?limit=50");
        assertThat(proximas).hasSize(2);
        proximas.forEach(cuota -> assertThat(cuota.get("monto").decimalValue()).isLessThan(new BigDecimal("400")));
    }

    @Test
    void elSqlDeReportesFiltraPorPrestamistaAunqueRlsDejeVerTodo() throws Exception {
        // El test corre en el contexto de plataforma: RLS no filtra, así que solo queda el filtro explícito del SQL.
        datos.crearPrestamo(b.token(), 1000, 10, 3);
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires"));

        assertThat(reporteRepository.prestamosPorEstado(b.id())).containsExactly(entry(EstadoPrestamo.ACTIVO, 1L));
        assertThat(reporteRepository.resumenCobranza(b.id(), hoy).pendientes().monto()).isEqualByComparingTo("1100");
        assertThat(reporteRepository.esperadoPorSemana(b.id(), hoy, hoy.plusWeeks(4)).values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)).isEqualByComparingTo("1100");
        assertThat(reporteRepository.prestamosPorEstado(TestDatos.PRESTAMISTA_INICIAL).get(EstadoPrestamo.ACTIVO))
                .isPositive();
    }

    private JsonNode leer(String url) throws Exception {
        String respuesta = mockMvc.perform(get(url).header("Authorization", b.token()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("data");
    }

    private static BigDecimal sumar(JsonNode filas, String campo) {
        BigDecimal total = BigDecimal.ZERO;
        for (JsonNode fila : filas) {
            total = total.add(fila.get(campo).decimalValue());
        }
        return total;
    }
}
