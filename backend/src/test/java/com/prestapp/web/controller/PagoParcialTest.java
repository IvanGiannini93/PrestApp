package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import com.prestapp.application.usecase.MoraUseCase;
import com.prestapp.infrastructure.external.EmailService;
import com.prestapp.infrastructure.tenant.ContextoPrestamista;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pagos parciales y fecha real del cobro (B7): la cuota queda con saldo hasta completarse, el excedente se rechaza,
 * la fecha va de hoy a 30 días atrás (nunca antes del alta) y, si se pagó antes del vencimiento, se pagó a tiempo.
 */
@IntegrationTest
class PagoParcialTest {

    @MockBean
    private EmailService emailService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestDatos datos;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private Clock clock;

    @Autowired
    private MoraUseCase moraUseCase;

    private OtroPrestamista a;
    private LocalDate hoy;
    private JsonNode prestamo;
    private long cuota;
    private BigDecimal montoCuota;

    @BeforeEach
    void unPrestamo() throws Exception {
        a = datos.nuevoPrestamista();
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(a.id())) {
            hoy = LocalDate.now(clock);
        }
        prestamo = datos.crearPrestamo(a.token(), 1000, 10, 2);
        cuota = prestamo.at("/cuotas/0/id").asLong();
        montoCuota = prestamo.at("/cuotas/0/monto").decimalValue();
    }

    @Test
    void unPagoParcialDejaLaCuotaConSaldoYElSiguienteLaCompleta() throws Exception {
        BigDecimal saldoInicial = prestamo.get("saldoRestante").decimalValue();

        pagar("{\"medioPago\":\"EFECTIVO\",\"monto\":200}").andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.monto").value(200));

        JsonNode c = cuota();
        assertThat(c.get("estado").asText()).isEqualTo("PENDIENTE");
        assertThat(c.get("montoPagado").decimalValue()).isEqualByComparingTo("200");
        assertThat(c.get("saldo").decimalValue()).isEqualByComparingTo(montoCuota.subtract(new BigDecimal(200)));
        assertThat(c.get("fechaPago").isNull()).isTrue();
        assertThat(detalle().get("saldoRestante").decimalValue())
                .isEqualByComparingTo(saldoInicial.subtract(new BigDecimal(200)));

        // Sin monto, se cobra lo que falta.
        pagar("{\"medioPago\":\"TRANSFERENCIA\"}").andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.monto").value(montoCuota.subtract(new BigDecimal(200)).doubleValue()));
        c = cuota();
        assertThat(c.get("estado").asText()).isEqualTo("PAGADA");
        assertThat(c.get("saldo").decimalValue()).isEqualByComparingTo("0");
        assertThat(c.get("fechaPago").asText()).isEqualTo(hoy.toString());
        assertThat(detalle().get("saldoRestante").decimalValue())
                .isEqualByComparingTo(saldoInicial.subtract(montoCuota));
    }

    @Test
    void elExcedenteSeRechazaSinTocarNada() throws Exception {
        pagar("{\"medioPago\":\"EFECTIVO\",\"monto\":%s}".formatted(montoCuota.add(BigDecimal.ONE)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("supera lo que falta")));
        pagar("{\"medioPago\":\"EFECTIVO\",\"monto\":0}").andExpect(status().isBadRequest());
        pagar("{\"medioPago\":\"EFECTIVO\",\"monto\":10.555}").andExpect(status().isBadRequest());

        pagar("{\"medioPago\":\"EFECTIVO\",\"monto\":100}").andExpect(status().isCreated());
        pagar("{\"medioPago\":\"EFECTIVO\",\"monto\":%s}".formatted(montoCuota))
                .andExpect(status().isBadRequest());
        assertThat(cuota().get("montoPagado").decimalValue()).isEqualByComparingTo("100");
    }

    @Test
    void laFechaVaDeHoyATreintaDiasAtrasYNuncaAntesDelAlta() throws Exception {
        pagar(conFecha(hoy.plusDays(1))).andExpect(status().isBadRequest());
        // El préstamo se dio de alta hoy: ayer es antes del alta.
        pagar(conFecha(hoy.minusDays(1))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("alta del préstamo")));

        darDeAltaHace(40);
        pagar(conFecha(hoy.minusDays(31))).andExpect(status().isBadRequest());
        pagar(conFecha(hoy.minusDays(30))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.fechaPago").value(hoy.minusDays(30).toString()));
        assertThat(cuota().get("fechaPago").asText()).isEqualTo(hoy.minusDays(30).toString());
    }

    @Test
    void siSePagoAntesDelVencimientoLaCuotaEnMoraQuedaPagadaATiempo() throws Exception {
        darDeAltaHace(20);
        vencerHace(10);
        assertThat(cuota().get("estado").asText()).isEqualTo("EN_MORA");

        LocalDate real = hoy.minusDays(12);
        pagar(conFecha(real)).andExpect(status().isCreated());

        JsonNode c = cuota();
        assertThat(c.get("estado").asText()).isEqualTo("PAGADA");
        assertThat(c.get("fechaPago").asText()).isEqualTo(real.toString());
        assertThat(LocalDate.parse(c.get("fechaPago").asText()))
                .isBefore(LocalDate.parse(c.get("fechaVencimiento").asText()));
        assertThat(detalle().get("estado").asText()).isEqualTo("ACTIVO");
    }

    @Test
    void unPagoParcialDeUnaCuotaEnMoraLaDejaEnMoraYBajaLoAtrasado() throws Exception {
        darDeAltaHace(20);
        vencerHace(5);
        pagar("{\"medioPago\":\"EFECTIVO\",\"monto\":300}").andExpect(status().isCreated());

        assertThat(cuota().get("estado").asText()).isEqualTo("EN_MORA");
        JsonNode atrasadas = leer(get("/api/v1/reportes/atrasadas"));
        BigDecimal falta = montoCuota.subtract(new BigDecimal(300));
        assertThat(atrasadas.get("totalAtrasado").decimalValue()).isEqualByComparingTo(falta);
        assertThat(atrasadas.at("/pagina/content/0/saldoCuota").decimalValue()).isEqualByComparingTo(falta);
    }

    @Test
    void anularUnoDeLosPagosDeUnaCuotaPagadaLaReabreConElOtro() throws Exception {
        long primero = leerPago(pagar("{\"medioPago\":\"EFECTIVO\",\"monto\":400}"));
        pagar("{\"medioPago\":\"EFECTIVO\"}").andExpect(status().isCreated());
        assertThat(cuota().get("estado").asText()).isEqualTo("PAGADA");

        mockMvc.perform(post("/api/v1/pagos/{id}/anular", primero).header("Authorization", a.token())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Se cargó dos veces\"}"))
                .andExpect(status().isOk());

        JsonNode c = cuota();
        assertThat(c.get("estado").asText()).isEqualTo("PENDIENTE");
        assertThat(c.get("saldo").decimalValue()).isEqualByComparingTo("400");
        assertThat(c.get("fechaPago").isNull()).isTrue();
    }

    // ----- Ayudas -----------------------------------------------------------------------------------------------

    private ResultActions pagar(String body) throws Exception {
        return mockMvc.perform(post("/api/v1/cuotas/{id}/pagos", cuota).header("Authorization", a.token())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String conFecha(LocalDate fecha) {
        return "{\"medioPago\":\"EFECTIVO\",\"fecha\":\"%s\"}".formatted(fecha);
    }

    private long leerPago(ResultActions resultado) throws Exception {
        String respuesta = resultado.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).at("/data/id").asLong();
    }

    private JsonNode detalle() throws Exception {
        return leer(get("/api/v1/prestamos/{id}", prestamo.get("id").asLong()));
    }

    private JsonNode cuota() throws Exception {
        for (JsonNode c : detalle().get("cuotas")) {
            if (c.get("id").asLong() == cuota) {
                return c;
            }
        }
        throw new AssertionError("No está la cuota " + cuota);
    }

    private JsonNode leer(org.springframework.test.web.servlet.RequestBuilder pedido) throws Exception {
        var conToken = (org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder) pedido;
        String respuesta = mockMvc.perform(conToken.header("Authorization", a.token()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("data");
    }

    private void darDeAltaHace(int dias) {
        jdbcTemplate.update("UPDATE prestamos SET created_at = ? WHERE id = ?",
                hoy.minusDays(dias).atTime(10, 0), prestamo.get("id").asLong());
    }

    /** Corre el vencimiento de la primera cuota {@code dias} atrás y corre la mora del prestamista. */
    private void vencerHace(int dias) {
        jdbcTemplate.update("UPDATE cuotas SET fecha_vencimiento = ? WHERE id = ?", hoy.minusDays(dias), cuota);
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(a.id())) {
            moraUseCase.actualizarMora(hoy);
        }
    }
}
