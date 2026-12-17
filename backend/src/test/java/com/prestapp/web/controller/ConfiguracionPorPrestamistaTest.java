package com.prestapp.web.controller;

import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import com.prestapp.application.config.ReglasPrestamo;
import com.prestapp.application.service.ConfiguracionPrestamistas;
import com.prestapp.domain.model.ConfiguracionPrestamista;
import com.prestapp.domain.repository.ConfiguracionPrestamistaRepository;
import com.prestapp.infrastructure.external.EmailService;
import com.prestapp.infrastructure.tenant.ContextoPrestamista;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.concurrent.CompletableFuture;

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

    @Autowired
    private ConfiguracionPrestamistas configuraciones;

    @Autowired
    private ConfiguracionPrestamistaRepository repository;

    @Autowired
    private TransactionTemplate transaccion;

    @Autowired
    private JdbcTemplate jdbcTemplate;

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
    void elNombreVisibleSeVeEnElLoginYEnLaSesionDeCadaPrestamista() throws Exception {
        guardar(a, 1000, 5000, ZONA_A).andExpect(status().isOk());
        String slugA = jdbcTemplate.queryForObject("SELECT slug FROM prestamistas WHERE id = ?", String.class, a.id());
        String slugB = jdbcTemplate.queryForObject("SELECT slug FROM prestamistas WHERE id = ?", String.class, b.id());

        mockMvc.perform(get("/api/v1/prestamistas/{slug}", slugA))
                .andExpect(jsonPath("$.data.nombre").value("Préstamos de prueba"));
        mockMvc.perform(post("/api/v1/auth/login").header("Host", slugA + ".prestapp.test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}"
                                .formatted(a.usernameAdmin(), TestDatos.PASSWORD_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.prestamista").value("Préstamos de prueba"));
        // B no cambió su configuración: conserva el nombre de la plantilla (el del prestamista).
        mockMvc.perform(get("/api/v1/prestamistas/{slug}", slugB))
                .andExpect(jsonPath("$.data.nombre").value(org.hamcrest.Matchers.startsWith("Prestamista ")));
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
    void valoresFueraDeLoQueAdmiteLaBaseSeRechazanConUn400() throws Exception {
        guardarCon(a, "\"tasaMaxima\":1000").andExpect(status().isBadRequest());
        guardarCon(a, "\"montoMaximo\":99999999999999").andExpect(status().isBadRequest());
        guardarCon(a, "\"plazoMaximo\":2000000000").andExpect(status().isBadRequest());
        guardarCon(a, "\"diasGraciaMaximo\":100000").andExpect(status().isBadRequest());
    }

    @Test
    void laCacheSeDescartaAlConfirmarAunqueOtroPedidoLaVuelvaACargarAntes() throws Exception {
        transaccion.executeWithoutResult(estado -> {
            ConfiguracionPrestamista configuracion = repository.findByPrestamistaId(a.id()).orElseThrow();
            configuracion.setMontoMaximo(new BigDecimal("7777"));
            repository.save(configuracion);
            configuraciones.olvidar(a.id());
            // Otro pedido de A, antes del commit: lee la fila vieja y la vuelve a cachear.
            CompletableFuture.runAsync(() -> {
                try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(a.id())) {
                    configuraciones.de(a.id());
                }
            }).join();
        });

        assertThat(configuraciones.de(a.id()).reglas().montoMaximo()).isEqualByComparingTo("7777");
    }

    @Test
    void unaZonaHorariaInexistenteSeRechaza() throws Exception {
        guardar(a, 1000, 5000, "Marte/Olympus").andExpect(status().isBadRequest());
        // Un offset fijo no sigue los cambios de horario: solo regiones IANA.
        guardar(a, 1000, 5000, "+03:00").andExpect(status().isBadRequest());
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

    /** Guarda una configuración válida con un campo reemplazado ({@code "campo":valor}). */
    private ResultActions guardarCon(OtroPrestamista prestamista, String campo) throws Exception {
        String nombre = campo.substring(0, campo.indexOf(':'));
        String body = """
                {"montoMinimo":1000,"montoMaximo":5000,"tasaMinima":0.1,"tasaMaxima":100,"plazoMinimo":1,
                 "plazoMaximo":365,"diasGraciaMaximo":30,"zonaHoraria":"%s",
                 "nombreVisible":"Préstamos de prueba","firmaMails":"Firma de prueba"}
                """.formatted(ZONA_A).replaceFirst(nombre + ":[^,}]+", campo);
        return mockMvc.perform(put("/api/v1/configuracion").header("Authorization", prestamista.token())
                .contentType(MediaType.APPLICATION_JSON).content(body));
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
