package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.repository.CuotaRepository;
import com.prestapp.infrastructure.external.EmailService;
import com.prestapp.infrastructure.tenant.ContextoPrestamista;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Listado de préstamos (B4): próxima cuota de cada uno y orden por próximo vencimiento.
 */
@IntegrationTest
class ListadoPrestamosTest {

    @MockBean
    private EmailService emailService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestDatos datos;

    @Autowired
    private CuotaRepository cuotaRepository;

    @Autowired
    private TransactionTemplate transaccion;

    @Autowired
    private Clock clock;

    @Autowired
    private ObjectMapper objectMapper;

    private OtroPrestamista a;
    private LocalDate hoy;

    @BeforeEach
    void unPrestamista() {
        a = datos.nuevoPrestamista();
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(a.id())) {
            hoy = LocalDate.now(clock);
        }
    }

    @Test
    void cadaPrestamoTraeSuProximaCuotaYSeOrdenaPorVencimiento() throws Exception {
        JsonNode lejano = datos.crearPrestamo(a.token(), 1000, 10, 2);
        JsonNode cercano = datos.crearPrestamo(a.token(), 2000, 10, 2);
        JsonNode medio = datos.crearPrestamo(a.token(), 3000, 10, 2);
        JsonNode terminado = datos.crearPrestamo(a.token(), 1000, 10, 2);
        moverCuotas(lejano, 20);
        moverCuotas(cercano, 3);
        moverCuotas(medio, 10);
        datos.pagar(a.token(), terminado.at("/cuotas/0/id").asLong());
        datos.pagar(a.token(), terminado.at("/cuotas/1/id").asLong());

        JsonNode porVencimiento = listar("VENCIMIENTO");
        assertThat(ids(porVencimiento)).containsExactly(id(cercano), id(medio), id(lejano), id(terminado));

        JsonNode primero = porVencimiento.get(0);
        assertThat(primero.get("proximaCuotaFecha").asText()).isEqualTo(hoy.plusDays(3).toString());
        assertThat(primero.get("proximaCuotaMonto").decimalValue())
                .isEqualByComparingTo(cercano.at("/cuotas/0/monto").decimalValue());
        assertThat(porVencimiento.get(3).get("proximaCuotaFecha").isNull()).as("terminado: sin próxima").isTrue();

        // Por defecto, del más nuevo al más viejo.
        assertThat(ids(listar(null))).containsExactly(id(terminado), id(medio), id(cercano), id(lejano));
    }

    @Test
    void conUnaCuotaPagadaLaProximaEsLaSiguiente() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(a.token(), 1000, 10, 3);
        datos.pagar(a.token(), prestamo.at("/cuotas/0/id").asLong());

        JsonNode fila = listar("VENCIMIENTO").get(0);
        assertThat(fila.get("proximaCuotaFecha").asText()).isEqualTo(prestamo.at("/cuotas/1/fechaVencimiento").asText());
    }

    @Test
    void unOrdenDesconocidoSeRechaza() throws Exception {
        mockMvc.perform(get("/api/v1/prestamos").param("orden", "ALFABETICO").header("Authorization", a.token()))
                .andExpect(status().isBadRequest());
    }

    // ----- Ayudas -----------------------------------------------------------------------------------------------

    /** Corre las cuotas del préstamo para que la primera venza dentro de {@code dias} (y las demás, cada 7). */
    private void moverCuotas(JsonNode prestamo, int dias) {
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(a.id())) {
            transaccion.executeWithoutResult(estado -> {
                for (int i = 0; i < prestamo.get("cuotas").size(); i++) {
                    Cuota cuota = cuotaRepository.findById(prestamo.at("/cuotas/" + i + "/id").asLong()).orElseThrow();
                    cuota.setFechaVencimiento(hoy.plusDays(dias + 7L * i));
                    cuotaRepository.save(cuota);
                }
            });
        }
    }

    private JsonNode listar(String orden) throws Exception {
        var pedido = get("/api/v1/prestamos").param("estado", "TODOS").header("Authorization", a.token());
        if (orden != null) {
            pedido.param("orden", orden);
        }
        String respuesta = mockMvc.perform(pedido).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).at("/data/content");
    }

    private static long id(JsonNode prestamo) {
        return prestamo.get("id").asLong();
    }

    private static List<Long> ids(JsonNode filas) {
        List<Long> ids = new ArrayList<>();
        filas.forEach(f -> ids.add(f.get("id").asLong()));
        return ids;
    }
}
