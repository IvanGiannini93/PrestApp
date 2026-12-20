package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import com.prestapp.application.usecase.MoraUseCase;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.repository.CuotaRepository;
import com.prestapp.infrastructure.external.EmailService;
import com.prestapp.infrastructure.tenant.ContextoPrestamista;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Préstamos atrasados para el inicio del admin (B3): una sola llamada, paginada, con días de atraso, teléfono y la
 * cuota a cobrar primero.
 */
@IntegrationTest
class AtrasadasTest {

    @MockBean
    private EmailService emailService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestDatos datos;

    @Autowired
    private CuotaRepository cuotaRepository;

    @Autowired
    private MoraUseCase moraUseCase;

    @Autowired
    private TransactionTemplate transaccion;

    @Autowired
    private Clock clock;

    @Autowired
    private ObjectMapper objectMapper;

    private OtroPrestamista a;

    @BeforeEach
    void unPrestamista() {
        a = datos.nuevoPrestamista();
    }

    @Test
    void sinAtrasosElTotalEsCeroYLaPaginaVieneVacia() throws Exception {
        datos.crearPrestamo(a.token(), 1000, 10, 3);

        JsonNode atrasadas = leer(get("/api/v1/reportes/atrasadas"));
        assertThat(atrasadas.get("totalAtrasado").decimalValue()).isZero();
        assertThat(atrasadas.at("/pagina/content")).isEmpty();
        assertThat(atrasadas.at("/pagina/totalElements").asLong()).isZero();
    }

    @Test
    void cadaPrestamoAtrasadoTraeQuienDebeCuantoDesdeCuandoYLaCuotaMasVieja() throws Exception {
        JsonNode viejo = datos.crearPrestamo(a.token(), 1000, 10, 3);
        JsonNode reciente = datos.crearPrestamo(a.token(), 2000, 10, 2);
        datos.crearPrestamo(a.token(), 1000, 10, 2); // al día: no aparece
        LocalDate hoy = vencer(viejo, 10, 3);
        vencer(reciente, 5);

        JsonNode atrasadas = leer(get("/api/v1/reportes/atrasadas"));
        JsonNode filas = atrasadas.at("/pagina/content");
        assertThat(filas).hasSize(2);
        assertThat(atrasadas.at("/pagina/totalElements").asLong()).isEqualTo(2);
        // Las dos cuotas atrasadas del viejo y la del reciente.
        mismoMonto(atrasadas.get("totalAtrasado"), sumaDeCuotas(viejo, 2).add(sumaDeCuotas(reciente, 1)));

        JsonNode primera = filas.get(0);
        assertThat(primera.get("prestamoId").asLong()).isEqualTo(viejo.get("id").asLong());
        assertThat(primera.get("clienteId").asLong()).isEqualTo(viejo.get("clienteId").asLong());
        assertThat(primera.get("cuotasAtrasadas").asLong()).isEqualTo(2);
        assertThat(primera.get("cuotaId").asLong()).isEqualTo(viejo.at("/cuotas/0/id").asLong());
        assertThat(primera.get("numeroCuota").asInt()).isEqualTo(1);
        assertThat(primera.get("fechaVencimiento").asText()).isEqualTo(hoy.minusDays(10).toString());
        assertThat(primera.get("diasDeAtraso").asLong()).isEqualTo(10);
        assertThat(primera.get("clienteTelefono").asText()).isEqualTo("1100000000");
        assertThat(primera.get("clienteNombre").asText()).isEqualTo("Test Datos");
        mismoMonto(primera.get("totalAtrasado"), sumaDeCuotas(viejo, 2));

        JsonNode segunda = filas.get(1);
        assertThat(segunda.get("prestamoId").asLong()).isEqualTo(reciente.get("id").asLong());
        assertThat(segunda.get("cuotasAtrasadas").asLong()).isEqualTo(1);
        assertThat(segunda.get("diasDeAtraso").asLong()).isEqualTo(5);
    }

    @Test
    void lasPaginasRecorrenTodosYElTotalEsDeLaCarteraEntera() throws Exception {
        JsonNode viejo = datos.crearPrestamo(a.token(), 1000, 10, 2);
        JsonNode reciente = datos.crearPrestamo(a.token(), 1000, 10, 2);
        vencer(viejo, 9);
        vencer(reciente, 2);

        JsonNode primeraPagina = leer(get("/api/v1/reportes/atrasadas").param("page", "0").param("size", "1"));
        JsonNode segundaPagina = leer(get("/api/v1/reportes/atrasadas").param("page", "1").param("size", "1"));

        assertThat(primeraPagina.at("/pagina/content/0/prestamoId").asLong()).isEqualTo(viejo.get("id").asLong());
        assertThat(segundaPagina.at("/pagina/content/0/prestamoId").asLong()).isEqualTo(reciente.get("id").asLong());
        assertThat(primeraPagina.at("/pagina/totalElements").asLong()).isEqualTo(2);
        assertThat(primeraPagina.at("/pagina/last").asBoolean()).isFalse();
        assertThat(segundaPagina.at("/pagina/last").asBoolean()).isTrue();
        mismoMonto(segundaPagina.get("totalAtrasado"), sumaDeCuotas(viejo, 1).add(sumaDeCuotas(reciente, 1)));
    }

    @Test
    void lasProximasCuotasTraenPrestamoClienteYTelefono() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(a.token(), 1000, 10, 2);

        JsonNode proxima = leer(get("/api/v1/reportes/proximas-cuotas").param("limit", "1")).get(0);
        assertThat(proxima.get("prestamoId").asLong()).isEqualTo(prestamo.get("id").asLong());
        assertThat(proxima.get("clienteId").asLong()).isEqualTo(prestamo.get("clienteId").asLong());
        assertThat(proxima.get("clienteTelefono").asText()).isEqualTo("1100000000");
        assertThat(proxima.get("clienteNombre").asText()).isEqualTo("Test Datos");
    }

    // ----- Ayudas -----------------------------------------------------------------------------------------------

    /**
     * Corre los vencimientos de las primeras cuotas de un préstamo a hace tantos días y pasa la mora, en el contexto
     * de A.
     *
     * @return el «hoy» de A
     */
    private LocalDate vencer(JsonNode prestamo, int... diasAtras) {
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(a.id())) {
            LocalDate hoy = LocalDate.now(clock);
            transaccion.executeWithoutResult(estado -> {
                for (int i = 0; i < diasAtras.length; i++) {
                    Cuota cuota = cuotaRepository.findById(prestamo.at("/cuotas/" + i + "/id").asLong()).orElseThrow();
                    cuota.setFechaVencimiento(hoy.minusDays(diasAtras[i]));
                    cuotaRepository.save(cuota);
                }
            });
            moraUseCase.actualizarMora(hoy);
            return hoy;
        }
    }

    private static BigDecimal sumaDeCuotas(JsonNode prestamo, int cuantas) {
        BigDecimal suma = BigDecimal.ZERO;
        for (int i = 0; i < cuantas; i++) {
            suma = suma.add(prestamo.at("/cuotas/" + i + "/monto").decimalValue());
        }
        return suma;
    }

    /** Montos iguales sin importar la escala (1100 = 1100.00). */
    private static void mismoMonto(JsonNode valor, BigDecimal esperado) {
        assertThat(valor.decimalValue()).isEqualByComparingTo(esperado);
    }

    private JsonNode leer(MockHttpServletRequestBuilder pedido) throws Exception {
        String respuesta = mockMvc.perform(pedido.header("Authorization", a.token()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("data");
    }
}
