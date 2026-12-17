package com.prestapp.web.controller;

import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import com.prestapp.application.config.ReglasPrestamo;
import com.prestapp.infrastructure.external.EmailService;
import com.prestapp.infrastructure.tenant.ContextoPrestamista;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Configuración por prestamista: reglas de préstamo, zona horaria ("hoy"), nombre visible y firma.
 */
@IntegrationTest
class ConfiguracionPorPrestamistaTest {

    private static final String ZONA_A = "America/Argentina/Buenos_Aires";
    /** UTC+14: siempre es un día distinto (o el mismo con otra hora) que en Buenos Aires. */
    private static final String ZONA_B = "Pacific/Kiritimati";

    @MockBean
    private EmailService emailService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestDatos datos;

    @Autowired
    private ReglasPrestamo plantilla;

    @Autowired
    private Clock clock;

    private OtroPrestamista a;
    private OtroPrestamista b;

    @BeforeEach
    void dosPrestamistas() {
        a = datos.nuevoPrestamista();
        b = datos.nuevoPrestamista();
    }

    @Test
    void unPrestamistaNuevoArrancaConLaPlantilla() throws Exception {
        mockMvc.perform(get("/api/v1/configuracion").header("Authorization", a.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.montoMinimo").value(plantilla.montoMinimo().doubleValue()))
                .andExpect(jsonPath("$.data.montoMaximo").value(plantilla.montoMaximo().doubleValue()))
                .andExpect(jsonPath("$.data.plazoMaximo").value(plantilla.plazoMaximo()))
                .andExpect(jsonPath("$.data.zonaHoraria").value(ZONA_A))
                .andExpect(jsonPath("$.data.nombreVisible").isNotEmpty());
    }

    @Test
    void dosPrestamistasConMontosMaximosDistintosValidanCadaUnoConElSuyo() throws Exception {
        guardar(a, 1000, 5000, ZONA_A).andExpect(status().isOk());
        guardar(b, 1000, 50000, ZONA_A).andExpect(status().isOk());

        crearPrestamo(a, 10000)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").value(hasItem("El monto máximo es 5,000")));
        crearPrestamo(b, 10000).andExpect(status().isCreated());
    }

    @Test
    void noSeGuardaUnMinimoMayorQueElMaximo() throws Exception {
        guardar(a, 9000, 5000, ZONA_A)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El monto mínimo no puede ser mayor que el máximo"));

        mockMvc.perform(get("/api/v1/configuracion").header("Authorization", a.token()))
                .andExpect(jsonPath("$.data.montoMaximo").value(plantilla.montoMaximo().doubleValue()));
    }

    @Test
    void unaZonaHorariaInexistenteSeRechaza() throws Exception {
        guardar(a, 1000, 5000, "Marte/Olympus").andExpect(status().isBadRequest());
    }

    @Test
    void elHoyDeCadaPrestamistaSaleDeSuZonaHoraria() throws Exception {
        guardar(b, 1000, 5000, ZONA_B).andExpect(status().isOk());

        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(a.id())) {
            assertThat(clock.getZone()).isEqualTo(ZoneId.of(ZONA_A));
        }
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(b.id())) {
            assertThat(clock.getZone()).isEqualTo(ZoneId.of(ZONA_B));
            assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.now(ZoneId.of(ZONA_B)));
        }
        // Contexto de plataforma (el de los tests): la zona de la plantilla.
        assertThat(clock.getZone()).isEqualTo(ZoneId.of(ZONA_A));
    }

    private ResultActions guardar(OtroPrestamista prestamista, int montoMinimo, int montoMaximo, String zona)
            throws Exception {
        return mockMvc.perform(put("/api/v1/configuracion").header("Authorization", prestamista.token())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"montoMinimo":%d,"montoMaximo":%d,"tasaMinima":0.1,"tasaMaxima":100,"plazoMinimo":1,
                         "plazoMaximo":365,"diasGraciaMaximo":30,"zonaHoraria":"%s",
                         "nombreVisible":"Préstamos de prueba","firmaMails":"Firma de prueba"}
                        """.formatted(montoMinimo, montoMaximo, zona)));
    }

    private ResultActions crearPrestamo(OtroPrestamista prestamista, int monto) throws Exception {
        long clienteId = datos.crearCliente(prestamista.token());
        LocalDate inicio = LocalDate.now(ZoneId.of(ZONA_B)).plusDays(7);
        return mockMvc.perform(post("/api/v1/prestamos").header("Authorization", prestamista.token())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"clienteId":%d,"monto":%d,"tasaInteres":10,"plazo":3,"frecuencia":"SEMANAL","fechaInicio":"%s","diasGracia":0}
                        """.formatted(clienteId, monto, inicio)));
    }
}
