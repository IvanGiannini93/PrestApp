package com.prestapp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Alta de clientes y préstamos por la API, para los tests que necesitan datos de negocio.
 * Los tests que lo usan deben mockear {@code EmailService} (el alta de cliente manda un mail).
 */
@Component
public class TestDatos {

    /** Prestamista que crea la migración V20 (el primero, id 1): el de los admins de los tests. */
    public static final long PRESTAMISTA_INICIAL = 1L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TestTokens tokens;

    /**
     * Crea un cliente nuevo.
     *
     * @return ID del cliente
     */
    public long crearCliente() throws Exception {
        String unico = UUID.randomUUID().toString().substring(0, 8);
        String body = """
                {"nombre":"Test","apellido":"Datos","documento":"%s","telefono":"1100000000","email":"td-%s@test.com"}
                """.formatted(unico, unico);
        return postAdmin("/api/v1/clientes", body).at("/data/id").asLong();
    }

    /**
     * Crea un préstamo semanal para un cliente nuevo, con primer cobro dentro de una semana.
     *
     * @param monto  capital
     * @param tasa   tasa de interés en porcentaje
     * @param cuotas cantidad de cuotas
     * @return préstamo creado (campo {@code data} de la respuesta), con sus cuotas
     */
    public JsonNode crearPrestamo(int monto, int tasa, int cuotas) throws Exception {
        LocalDate inicio = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")).plusDays(7);
        String body = """
                {"clienteId":%d,"monto":%d,"tasaInteres":%d,"plazo":%d,"frecuencia":"SEMANAL","fechaInicio":"%s","diasGracia":0}
                """.formatted(crearCliente(), monto, tasa, cuotas, inicio);
        return postAdmin("/api/v1/prestamos", body).get("data");
    }

    /**
     * Lee un préstamo con sus cuotas.
     *
     * @param prestamoId ID del préstamo
     * @return campo {@code data} de la respuesta
     */
    public JsonNode prestamo(long prestamoId) throws Exception {
        String respuesta = mockMvc.perform(get("/api/v1/prestamos/{id}", prestamoId)
                        .header("Authorization", tokens.admin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("data");
    }

    /**
     * Paga una cuota en efectivo.
     *
     * @param cuotaId ID de la cuota
     * @return pago registrado (campo {@code data} de la respuesta)
     */
    public JsonNode pagar(long cuotaId) throws Exception {
        return postAdmin("/api/v1/cuotas/" + cuotaId + "/pagos", "{\"medioPago\":\"EFECTIVO\"}").get("data");
    }

    private JsonNode postAdmin(String url, String body) throws Exception {
        String respuesta = mockMvc.perform(post(url)
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta);
    }
}
