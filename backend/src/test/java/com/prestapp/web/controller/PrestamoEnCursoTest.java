package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Préstamos en curso: los que se venían cobrando antes de cargarlos (ej. desde un cuaderno). Se cargan con su primer
 * cobro pasado y lo ya cobrado; el reloj es fijo y pasado, y cada test usa un prestamista propio.
 */
@IntegrationTest
@Import(PrestamoEnCursoTest.RelojFijo.class)
class PrestamoEnCursoTest {

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final LocalDate HOY = LocalDate.of(2021, 6, 15);

    @TestConfiguration
    static class RelojFijo {
        @Bean
        @Primary
        Clock relojFijo() {
            return Clock.fixed(HOY.atStartOfDay(ZONA).plusHours(12).toInstant(), ZONA);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestDatos datos;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmailService emailService;

    private String token;
    private long clienteId;

    @BeforeEach
    void prestamistaPropio() throws Exception {
        token = datos.nuevoPrestamista().token();
        clienteId = datos.crearCliente(token);
    }

    @Test
    void loYaCobradoQuedaPagadoYLasVencidasEnMora() throws Exception {
        // 8 cuotas semanales de 1250 que empezaron hace 5 semanas: vencen -35, -28, -21, -14, -7, 0, +7 y +14 días.
        JsonNode prestamo = data(crear("""
                "enCurso":true,"cuotasCobradas":3,"pagoParcial":100""", HOY.minusWeeks(5))
                .andExpect(status().isCreated()));

        JsonNode cuotas = prestamo.get("cuotas");
        for (int i = 0; i < 3; i++) {
            assertThat(cuotas.get(i).get("estado").asText()).isEqualTo("PAGADA");
            assertThat(cuotas.get(i).get("fechaPago").asText()).isEqualTo(cuotas.get(i).get("fechaVencimiento").asText());
        }
        assertThat(cuotas.get(3).get("estado").asText()).isEqualTo("EN_MORA");
        assertThat(cuotas.get(3).get("montoPagado").decimalValue()).isEqualByComparingTo("100");
        assertThat(cuotas.get(4).get("estado").asText()).isEqualTo("EN_MORA");
        assertThat(cuotas.get(5).get("estado").asText()).as("vence hoy: todavía no está atrasada").isEqualTo("PENDIENTE");
        assertThat(cuotas.get(7).get("estado").asText()).isEqualTo("PENDIENTE");
        assertThat(prestamo.get("estado").asText()).isEqualTo("EN_MORA");
        assertThat(prestamo.get("saldoRestante").decimalValue()).isEqualByComparingTo("6150");

        // Cada cobro anterior quedó en el historial, con su medio propio.
        JsonNode pagos = data(mockMvc.perform(get("/api/v1/prestamos/{id}/pagos", prestamo.get("id").asLong())
                .header("Authorization", token)).andExpect(status().isOk()));
        assertThat(pagos).hasSize(4);
        assertThat(pagos.findValuesAsText("medioPago")).containsOnly("CARGA_INICIAL");

        // Desde ahí se cobra como siempre: lo que falta de la cuota 4 la deja pagada.
        mockMvc.perform(post("/api/v1/cuotas/{id}/pagos", cuotas.get(3).get("id").asLong())
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"medioPago\":\"EFECTIVO\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.monto").value(1150));
    }

    @Test
    void sinCuotasCobradasTodasLasVencidasQuedanEnMora() throws Exception {
        JsonNode prestamo = data(crear("""
                "enCurso":true,"cuotasCobradas":0""", HOY.minusWeeks(1))
                .andExpect(status().isCreated()));
        assertThat(prestamo.get("cuotas").get(0).get("estado").asText()).isEqualTo("EN_MORA");
        assertThat(prestamo.get("saldoRestante").decimalValue()).isEqualByComparingTo("10000");
    }

    @Test
    void unPagoParcialEnCeroEsSinPagoParcial() throws Exception {
        JsonNode prestamo = data(crear("""
                "enCurso":true,"cuotasCobradas":1,"pagoParcial":0""", HOY.minusWeeks(1))
                .andExpect(status().isCreated()));
        assertThat(prestamo.get("saldoRestante").decimalValue()).isEqualByComparingTo("8750");
        assertThat(prestamo.at("/cuotas/1/montoPagado").decimalValue()).isEqualByComparingTo("0");
    }

    @Test
    void elPagoParcialTieneQueSerMenorQueLaCuota() throws Exception {
        crear("""
                "enCurso":true,"cuotasCobradas":1,"pagoParcial":1250""", HOY.minusWeeks(2))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "El pago parcial tiene que ser menor que la cuota #2: si se cobró entera, sumala a las cuotas cobradas"));
    }

    @Test
    void unPrestamoNuevoSigueSinAceptarUnPrimerCobroPasado() throws Exception {
        crear("""
                "cuotasCobradas":0""", HOY.minusDays(1))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").value(hasItem("La fecha de primer cobro no puede ser anterior a hoy")));
    }

    @Test
    void cargaInicialNoSeEligeAlCobrar() throws Exception {
        JsonNode prestamo = data(crear("""
                "enCurso":false""", HOY).andExpect(status().isCreated()));
        mockMvc.perform(post("/api/v1/cuotas/{id}/pagos", prestamo.at("/cuotas/0/id").asLong())
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"medioPago\":\"CARGA_INICIAL\"}"))
                .andExpect(status().isBadRequest());
    }

    /** 8000 al 25 % (10.000) en 8 cuotas semanales de 1250, con los campos extra que se pasen (JSON sin llaves). */
    private ResultActions crear(String extra, LocalDate inicio) throws Exception {
        return mockMvc.perform(post("/api/v1/prestamos")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"clienteId":%d,"monto":8000,"tasaInteres":25,"plazo":8,"frecuencia":"SEMANAL","fechaInicio":"%s","diasGracia":0,%s}
                        """.formatted(clienteId, inicio, extra)));
    }

    private JsonNode data(ResultActions resultado) throws Exception {
        return objectMapper.readTree(resultado.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8))
                .get("data");
    }
}
