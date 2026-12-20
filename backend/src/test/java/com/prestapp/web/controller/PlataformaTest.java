package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import com.prestapp.application.port.Mail;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Panel de la plataforma (SUPERADMIN): alta, edición, suspensión y reactivación de prestamistas, métricas sin datos
 * de clientes, y separación de roles (el superadmin no opera sobre un prestamista ni un admin sobre la plataforma).
 */
@IntegrationTest
class PlataformaTest {

    private static final String PANEL = "admin.prestapp.test";
    private static final Pattern CONTRASENA = Pattern.compile("Contraseña temporal: (\\S+)");

    @MockBean
    private EmailService emailService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TestDatos datos;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void elSuperadminEntraPorElPanelSinPrestamista() throws Exception {
        login(PANEL, "admin", "test-admin-pass")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rol").value("SUPERADMIN"));

        mockMvc.perform(get("/api/v1/auth/perfil").header("Authorization", superadmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rol").value("SUPERADMIN"));
        // Con la contraseña del superadmin no se entra a ningún prestamista.
        login("inicial.prestapp.test", "admin", "otra-cosa").andExpect(status().isUnauthorized());
    }

    @Test
    void altaCompletaConConfiguracionYAdminQueRecibeSuContrasenaPorMail() throws Exception {
        String slug = slugNuevo();
        String email = "duenio-" + slug + "@test.com";

        crear("Préstamos Nuevos", slug, email)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.slug").value(slug))
                .andExpect(jsonPath("$.data.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.data.url").value("https://" + slug + ".prestapp.test/login"))
                .andExpect(jsonPath("$.data.clientes").value(0));

        long id = jdbcTemplate.queryForObject("SELECT id FROM prestamistas WHERE slug = ?", Long.class, slug);
        assertThat(jdbcTemplate.queryForObject("SELECT nombre_visible FROM configuracion_prestamista "
                + "WHERE prestamista_id = ?", String.class, id)).isEqualTo("Préstamos Nuevos");

        Mail bienvenida = mailA(email);
        assertThat(bienvenida.remitente()).isEqualTo("Préstamos Nuevos");
        assertThat(bienvenida.cuerpo()).contains("https://" + slug + ".prestapp.test/login");
        Matcher contrasena = CONTRASENA.matcher(bienvenida.cuerpo());
        assertThat(contrasena.find()).isTrue();

        login(slug + ".prestapp.test", email, contrasena.group(1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rol").value("ADMIN"))
                .andExpect(jsonPath("$.data.debeCambiarPassword").value(true));
    }

    @Test
    void slugDuplicadoReservadoOInvalidoSeRechazaConUnMensajeClaro() throws Exception {
        String slug = slugNuevo();
        crear("Uno", slug, "uno-" + slug + "@test.com").andExpect(status().isCreated());

        crear("Dos", slug, "dos-" + slug + "@test.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ya existe un prestamista con el slug '" + slug + "'"));
        crear("Tres", "www", "tres@test.com")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El slug 'www' está reservado: elegí otro"));
        crear("Cuatro", "Mal_Slug", "cuatro@test.com").andExpect(status().isBadRequest());
        crear("Cinco", "-guion", "cinco@test.com").andExpect(status().isBadRequest());
    }

    @Test
    void alSuspenderSusUsuariosNoEntranNiSiguenOperandoYAlReactivarVuelven() throws Exception {
        OtroPrestamista prestamista = datos.nuevoPrestamista();
        String host = slug(prestamista) + ".prestapp.test";
        mockMvc.perform(get("/api/v1/clientes").header("Authorization", prestamista.token()))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/plataforma/prestamistas/{id}/suspender", prestamista.id())
                        .header("Authorization", superadmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.estado").value("SUSPENDIDO"));

        mockMvc.perform(get("/api/v1/clientes").header("Authorization", prestamista.token()))
                .andExpect(status().isUnauthorized());
        login(host, prestamista.usernameAdmin(), TestDatos.PASSWORD_ADMIN).andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/plataforma/prestamistas/{id}/reactivar", prestamista.id())
                        .header("Authorization", superadmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.estado").value("ACTIVO"));

        login(host, prestamista.usernameAdmin(), TestDatos.PASSWORD_ADMIN).andExpect(status().isOk());
    }

    @Test
    void elListadoTraeMetricasYNingunDatoDeLosClientes() throws Exception {
        OtroPrestamista prestamista = datos.nuevoPrestamista();
        datos.crearPrestamo(prestamista.token(), 1000, 10, 3);
        login(slug(prestamista) + ".prestapp.test", prestamista.usernameAdmin(), TestDatos.PASSWORD_ADMIN)
                .andExpect(status().isOk());

        String respuesta = mockMvc.perform(get("/api/v1/plataforma/prestamistas")
                        .header("Authorization", superadmin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode fila = null;
        for (JsonNode p : objectMapper.readTree(respuesta).get("data")) {
            if (p.get("id").asLong() == prestamista.id()) {
                fila = p;
            }
        }

        assertThat(fila).isNotNull();
        assertThat(fila.get("clientes").asLong()).isEqualTo(1);
        assertThat(fila.get("prestamosActivos").asLong()).isEqualTo(1);
        assertThat(fila.get("ultimoAcceso").isNull()).isFalse();
        List<String> campos = new ArrayList<>();
        fila.fieldNames().forEachRemaining(campos::add);
        assertThat(campos).containsExactlyInAnyOrder("id", "nombre", "slug", "url", "estado", "creadoEn", "clientes",
                "prestamosActivos", "ultimoAcceso", "emailAdmin");
        assertThat(fila.get("emailAdmin").asText()).isEqualTo(prestamista.usernameAdmin());
    }

    @Test
    void reenviarElAccesoLeDaAlAdminUnaContrasenaNuevaPorMail() throws Exception {
        String slug = slugNuevo();
        String email = "reenvio-" + slug + "@test.com";
        crear("Reenvío", slug, email).andExpect(status().isCreated());
        String primera = contrasenaEnviada(email);
        long id = jdbcTemplate.queryForObject("SELECT id FROM prestamistas WHERE slug = ?", Long.class, slug);

        mockMvc.perform(post("/api/v1/plataforma/prestamistas/{id}/reenviar-acceso", id)
                        .header("Authorization", superadmin()))
                .andExpect(status().isOk());

        String segunda = contrasenaEnviada(email);
        assertThat(segunda).isNotEqualTo(primera);
        login(slug + ".prestapp.test", email, primera).andExpect(status().isUnauthorized());
        login(slug + ".prestapp.test", email, segunda)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.debeCambiarPassword").value(true));
    }

    @Test
    void editarCambiaElNombreYNoElSlug() throws Exception {
        OtroPrestamista prestamista = datos.nuevoPrestamista();
        String slug = slug(prestamista);

        mockMvc.perform(put("/api/v1/plataforma/prestamistas/{id}", prestamista.id())
                        .header("Authorization", superadmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Nombre Nuevo\",\"slug\":\"otro-slug\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nombre").value("Nombre Nuevo"))
                .andExpect(jsonPath("$.data.slug").value(slug));
    }

    @Test
    void corregirElMailDelAdminLeMandaElAccesoAlNuevoYElViejoDejaDeEntrar() throws Exception {
        String slug = slugNuevo();
        String malo = "mal-" + slug + "@test.com";
        String bueno = "bien-" + slug + "@test.com";
        crear("Corrección", slug, malo).andExpect(status().isCreated());
        String primera = contrasenaEnviada(malo);
        long id = jdbcTemplate.queryForObject("SELECT id FROM prestamistas WHERE slug = ?", Long.class, slug);

        editar(id, "{\"nombre\":\"Corrección\",\"emailAdmin\":\"%s\"}".formatted(bueno.toUpperCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.emailAdmin").value(bueno));

        String nueva = contrasenaEnviada(bueno);
        login(slug + ".prestapp.test", malo, primera).andExpect(status().isUnauthorized());
        login(slug + ".prestapp.test", bueno, primera).andExpect(status().isUnauthorized());
        login(slug + ".prestapp.test", bueno, nueva)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.debeCambiarPassword").value(true));
    }

    @Test
    void conElMismoMailOSinMailNoSeReenviaNada() throws Exception {
        String slug = slugNuevo();
        String email = "igual-" + slug + "@test.com";
        crear("Igual", slug, email).andExpect(status().isCreated());
        String enviada = contrasenaEnviada(email);
        long id = jdbcTemplate.queryForObject("SELECT id FROM prestamistas WHERE slug = ?", Long.class, slug);

        editar(id, "{\"nombre\":\"Igual\",\"emailAdmin\":\"%s\"}".formatted(email)).andExpect(status().isOk());
        editar(id, "{\"nombre\":\"Igual\"}").andExpect(status().isOk());

        login(slug + ".prestapp.test", email, enviada).andExpect(status().isOk());
    }

    @Test
    void unAdminSinMailCambiaElNombreSinMandarMail() throws Exception {
        OtroPrestamista prestamista = datos.nuevoPrestamista();

        editar(prestamista.id(), "{\"nombre\":\"Solo nombre\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.emailAdmin").value(prestamista.usernameAdmin()));
    }

    @Test
    void unMailInvalidoOQueYaUsaOtroUsuarioSeRechaza() throws Exception {
        OtroPrestamista prestamista = datos.nuevoPrestamista();
        String delCliente = "otro-" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        jdbcTemplate.update("""
                INSERT INTO usuarios (prestamista_id, username, password, rol, intentos_fallidos, reset_token_intentos,
                                      debe_cambiar_password, credenciales_version, created_at)
                VALUES (?, ?, 'x', 'ADMIN', 0, 0, false, 0, now())""", prestamista.id(), delCliente);

        editar(prestamista.id(), "{\"nombre\":\"X\",\"emailAdmin\":\"no-es-un-mail\"}")
                .andExpect(status().isBadRequest());
        editar(prestamista.id(), "{\"nombre\":\"X\",\"emailAdmin\":\"%s\"}".formatted(delCliente))
                .andExpect(status().isConflict());
        login(slug(prestamista) + ".prestapp.test", prestamista.usernameAdmin(), TestDatos.PASSWORD_ADMIN)
                .andExpect(status().isOk());
    }

    @Test
    void elSuperadminNoUsaLosEndpointsDeUnPrestamista() throws Exception {
        String token = superadmin();
        for (String ruta : List.of("/api/v1/clientes", "/api/v1/prestamos", "/api/v1/reportes/cobranza",
                "/api/v1/configuracion", "/api/v1/mi-prestamo", "/api/v1/mis-cuotas")) {
            mockMvc.perform(get(ruta).header("Authorization", token)).andExpect(status().isForbidden());
        }
    }

    @Test
    void elSuperadminCambiaSuContrasena() throws Exception {
        cambiarContrasena(superadmin(), "test-admin-pass", "otra-clave-super");
        try {
            login(PANEL, "admin", "otra-clave-super").andExpect(status().isOk());
        } finally {
            String token = objectMapper.readTree(login(PANEL, "admin", "otra-clave-super")
                    .andReturn().getResponse().getContentAsString()).at("/data/token").asText();
            cambiarContrasena("Bearer " + token, "otra-clave-super", "test-admin-pass");
        }
    }

    private String contrasenaEnviada(String email) {
        Matcher contrasena = CONTRASENA.matcher(mailA(email).cuerpo());
        assertThat(contrasena.find()).isTrue();
        return contrasena.group(1);
    }

    private void cambiarContrasena(String token, String actual, String nueva) throws Exception {
        mockMvc.perform(patch("/api/v1/auth/cambiar-password").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"%s\",\"newPassword\":\"%s\"}".formatted(actual, nueva)))
                .andExpect(status().isOk());
    }

    private String superadmin() throws Exception {
        String respuesta = login(PANEL, "admin", "test-admin-pass")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + objectMapper.readTree(respuesta).at("/data/token").asText();
    }

    private ResultActions login(String host, String username, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login").header("Host", host)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)));
    }

    private ResultActions crear(String nombre, String slug, String email) throws Exception {
        return mockMvc.perform(post("/api/v1/plataforma/prestamistas").header("Authorization", superadmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"%s\",\"slug\":\"%s\",\"emailAdmin\":\"%s\"}".formatted(nombre, slug, email)));
    }

    private ResultActions editar(long id, String body) throws Exception {
        return mockMvc.perform(put("/api/v1/plataforma/prestamistas/{id}", id).header("Authorization", superadmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private Mail mailA(String destino) {
        ArgumentCaptor<Mail> mail = ArgumentCaptor.forClass(Mail.class);
        verify(emailService, atLeastOnce()).enviarDespuesDelCommit(mail.capture());
        return mail.getAllValues().stream().filter(m -> destino.equals(m.destino()))
                .reduce((anterior, ultimo) -> ultimo).orElseThrow();
    }

    private String slug(OtroPrestamista prestamista) {
        return jdbcTemplate.queryForObject("SELECT slug FROM prestamistas WHERE id = ?", String.class,
                prestamista.id());
    }

    private static String slugNuevo() {
        return "pn-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
