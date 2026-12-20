package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Portal del cliente (B10): cómo contactar y pagarle a su prestamista, y todos sus pagos con medio y anulados.
 */
@IntegrationTest
class PortalPagosTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestDatos datos;

    @Autowired
    private ObjectMapper objectMapper;

    private OtroPrestamista a;

    @BeforeEach
    void unPrestamista() {
        a = datos.nuevoPrestamista();
    }

    @Test
    void elClienteVeElTelefonoYElAliasQueCargoSuPrestamista() throws Exception {
        String tokenCliente = clienteConPrestamo().tokenCliente();
        JsonNode sinCargar = leer("/api/v1/mi-prestamista", tokenCliente);
        assertThat(sinCargar.get("telefono").isNull()).isTrue();
        assertThat(sinCargar.get("aliasPago").isNull()).isTrue();

        JsonNode config = leer("/api/v1/configuracion", a.token());
        ((com.fasterxml.jackson.databind.node.ObjectNode) config).put("telefonoContacto", " 11 5555-0000 ")
                .put("aliasPago", "presta.mos.demo");
        mockMvc.perform(put("/api/v1/configuracion").header("Authorization", a.token())
                        .contentType(MediaType.APPLICATION_JSON).content(config.toString()))
                .andExpect(status().isOk());

        JsonNode contacto = leer("/api/v1/mi-prestamista", tokenCliente);
        assertThat(contacto.get("nombre").asText()).isEqualTo(config.get("nombreVisible").asText());
        assertThat(contacto.get("telefono").asText()).isEqualTo("11 5555-0000");
        assertThat(contacto.get("aliasPago").asText()).isEqualTo("presta.mos.demo");

        // Sin los campos (un front viejo), quedan; vacíos, se borran.
        config = leer("/api/v1/configuracion", a.token());
        ((com.fasterxml.jackson.databind.node.ObjectNode) config).remove("telefonoContacto");
        ((com.fasterxml.jackson.databind.node.ObjectNode) config).put("aliasPago", "");
        mockMvc.perform(put("/api/v1/configuracion").header("Authorization", a.token())
                        .contentType(MediaType.APPLICATION_JSON).content(config.toString()))
                .andExpect(status().isOk());
        contacto = leer("/api/v1/mi-prestamista", tokenCliente);
        assertThat(contacto.get("telefono").asText()).isEqualTo("11 5555-0000");
        assertThat(contacto.get("aliasPago").isNull()).isTrue();
    }

    @Test
    void unTelefonoConLetrasSeRechaza() throws Exception {
        JsonNode config = leer("/api/v1/configuracion", a.token());
        ((com.fasterxml.jackson.databind.node.ObjectNode) config).put("telefonoContacto", "llamame");
        mockMvc.perform(put("/api/v1/configuracion").header("Authorization", a.token())
                        .contentType(MediaType.APPLICATION_JSON).content(config.toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void elClienteVeTodosSusPagosConMedioYLosAnuladosConSuMotivo() throws Exception {
        Cliente c = clienteConPrestamo();
        long primero = datos.pagar(a.token(), c.cuota(0)).get("id").asLong();
        long anulado = datos.pagar(a.token(), c.cuota(1)).get("id").asLong();
        mockMvc.perform(post("/api/v1/pagos/{id}/anular", anulado).header("Authorization", a.token())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Lo cargué dos veces\"}"))
                .andExpect(status().isOk());

        JsonNode pagos = leer("/api/v1/mis-pagos", c.tokenCliente());

        assertThat(pagos).hasSize(2);
        JsonNode vigente = buscar(pagos, primero);
        assertThat(vigente.get("medioPago").asText()).isEqualTo("EFECTIVO");
        assertThat(vigente.get("numeroCuota").asInt()).isEqualTo(1);
        assertThat(vigente.get("totalCuotas").asInt()).isEqualTo(3);
        assertThat(vigente.get("prestamoId").asLong()).isEqualTo(c.prestamoId());
        assertThat(vigente.get("anulado").asBoolean()).isFalse();
        assertThat(vigente.has("registradoPor")).as("no ve los usuarios internos").isFalse();
        JsonNode deAnulado = buscar(pagos, anulado);
        assertThat(deAnulado.get("anulado").asBoolean()).isTrue();
        assertThat(deAnulado.get("motivoAnulacion").asText()).isEqualTo("Lo cargué dos veces");

        // Otro cliente del mismo prestamista no los ve.
        assertThat(leer("/api/v1/mis-pagos", clienteConPrestamo().tokenCliente())).isEmpty();
    }

    // ----- Ayudas -----------------------------------------------------------------------------------------------

    private record Cliente(long prestamoId, JsonNode cuotas, String tokenCliente) {
        long cuota(int i) {
            return cuotas.get(i).get("id").asLong();
        }
    }

    private Cliente clienteConPrestamo() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(a.token(), 1000, 10, 3);
        return new Cliente(prestamo.get("id").asLong(), prestamo.get("cuotas"),
                datos.tokenCliente(a.id(), prestamo.get("clienteId").asLong()));
    }

    private static JsonNode buscar(JsonNode pagos, long id) {
        for (JsonNode pago : pagos) {
            if (pago.get("id").asLong() == id) {
                return pago;
            }
        }
        throw new AssertionError("no está el pago " + id);
    }

    private JsonNode leer(String url, String token) throws Exception {
        String respuesta = mockMvc.perform(get(url).header("Authorization", token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(respuesta).get("data");
    }
}
