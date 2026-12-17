package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestTokens;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * La aplicación toma "hoy" del {@link Clock} (acá, uno fijo en el pasado) y las reglas de la configuración del
 * prestamista, que al crearlo copia la plantilla {@code app.prestamos.*}.
 * La fecha fija es pasada a propósito: la detección de mora al arrancar no cambia los datos de otros tests.
 */
@IntegrationTest
@Import(RelojYReglasTest.RelojFijo.class)
@TestPropertySource(properties = "app.prestamos.monto-maximo=5000")
class RelojYReglasTest {

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final LocalDate HOY = LocalDate.of(2020, 3, 10);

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
    private TestTokens tokens;

    @Autowired
    private TestDatos datos;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmailService emailService;

    @Test
    void elPrimerCobroSeValidaContraElDiaDelReloj() throws Exception {
        long clienteId = datos.crearCliente();
        crear(clienteId, 3000, HOY.minusDays(1))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").value(hasItem("La fecha de primer cobro no puede ser anterior a hoy")));

        // Con el reloj del sistema, una fecha de 2020 sería "anterior a hoy"; con el reloj fijo es hoy.
        JsonNode prestamo = objectMapper.readTree(crear(clienteId, 3000, HOY)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("data");
        long cuotaId = prestamo.at("/cuotas/0/id").asLong();

        // Los reportes también usan el reloj: la cuota que vence "hoy" (10/03/2020) es una próxima cuota.
        String proximas = mockMvc.perform(get("/api/v1/reportes/proximas-cuotas?limit=50")
                        .header("Authorization", tokens.admin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(proximas).get("data").findValues("cuotaId"))
                .anyMatch(id -> id.asLong() == cuotaId);

        // No dejar un préstamo de 2020 activo en la base compartida.
        mockMvc.perform(patch("/api/v1/prestamos/{id}/cancelar", prestamo.get("id").asLong())
                        .header("Authorization", tokens.admin()))
                .andExpect(status().isOk());
    }

    @Test
    void unPrestamistaNuevoCopiaElMontoMaximoDeLaPlantilla() throws Exception {
        // La plantilla de este contexto (app.prestamos.monto-maximo=5000) se copia al crear el prestamista.
        String token = datos.nuevoPrestamista().token();
        crear(token, datos.crearCliente(token), 6000, HOY)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Error de validación"))
                .andExpect(jsonPath("$.errors").value(hasItem("El monto máximo es 5,000")));
    }

    private ResultActions crear(long clienteId, int monto, LocalDate inicio) throws Exception {
        return crear(tokens.admin(), clienteId, monto, inicio);
    }

    private ResultActions crear(String token, long clienteId, int monto, LocalDate inicio) throws Exception {
        return mockMvc.perform(post("/api/v1/prestamos")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"clienteId":%d,"monto":%d,"tasaInteres":10,"plazo":3,"frecuencia":"SEMANAL","fechaInicio":"%s","diasGracia":0}
                        """.formatted(clienteId, monto, inicio)));
    }
}
