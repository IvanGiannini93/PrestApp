package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestTokens;
import com.prestapp.application.usecase.MoraUseCase;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.repository.CuotaRepository;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Un cliente con el préstamo en mora lo sigue viendo en el portal.
 */
@IntegrationTest
class PortalClienteMoraTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestTokens tokens;

    @Autowired
    private TestDatos datos;

    @Autowired
    private CuotaRepository cuotaRepository;

    @Autowired
    private MoraUseCase moraUseCase;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmailService emailService;

    @Test
    void elPrestamoEnMoraYSusCuotasSeVenEnElPortal() throws Exception {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires"));
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 2);
        long prestamoId = prestamo.get("id").asLong();
        long clienteId = prestamo.get("clienteId").asLong();
        Cuota primera = cuotaRepository.findById(prestamo.at("/cuotas/0/id").asLong()).orElseThrow();
        primera.setFechaVencimiento(hoy.minusDays(3));
        cuotaRepository.save(primera);
        moraUseCase.actualizarMora(hoy);

        String email = leer(get("/api/v1/clientes/{id}", clienteId), tokens.admin()).at("/data/email").asText();
        String cliente = tokens.cliente(email, clienteId);

        JsonNode prestamos = leer(get("/api/v1/mi-prestamo"), cliente).get("data");
        assertThat(prestamos).hasSize(1);
        assertThat(prestamos.get(0).get("id").asLong()).isEqualTo(prestamoId);
        assertThat(prestamos.get(0).get("estado").asText()).isEqualTo("EN_MORA");

        JsonNode cuotas = leer(get("/api/v1/mis-cuotas"), cliente).get("data");
        assertThat(cuotas).hasSize(2);
        assertThat(cuotas.get(0).get("estado").asText()).isEqualTo("EN_MORA");
        assertThat(cuotas.get(1).get("estado").asText()).isEqualTo("PENDIENTE");
    }

    private JsonNode leer(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
                          String authorization) throws Exception {
        String respuesta = mockMvc.perform(request.header("Authorization", authorization))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta);
    }
}
