package com.prestapp.aislamiento;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.infrastructure.external.EmailService;
import com.prestapp.infrastructure.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Red de seguridad del multi-tenant: autenticado como el prestamista A (admin o cliente), ningún endpoint deja ver
 * ni tocar datos del prestamista B. Un recurso de otro prestamista responde 404 (no 403: no se revela que existe) y
 * la base de B queda igual.
 * <p>
 * Cada endpoint de la API tiene su caso, marcado con {@link Aisla}. {@link #todoEndpointTieneSuCasoDeAislamiento()}
 * falla si aparece un endpoint nuevo sin caso: agregá uno (o, si es público y no lee datos de un prestamista,
 * sumalo a {@link #PUBLICOS} con el motivo).
 * </p>
 */
@IntegrationTest
class AislamientoEntrePrestamistasTest {

    /** Tablas con datos de un prestamista: entran en el snapshot y llevan RLS (lo verifica {@link #todaTablaConPrestamistaEstaCubierta}). */
    private static final List<String> TABLAS_CON_PRESTAMISTA = List.of("clientes", "prestamos", "cuotas", "pagos", "usuarios",
            "configuracion_prestamista", "invitaciones", "logo_prestamista");

    /** Endpoints sin usuario autenticado (su aislamiento por prestamista lo prueba LoginPorPrestamistaTest). */
    private static final Map<String, String> PUBLICOS = Map.of(
            "POST /api/v1/auth/login", "público: busca el usuario solo dentro del prestamista del subdominio o slug",
            "POST /api/v1/auth/recuperar-password", "público: busca el usuario solo dentro del prestamista del pedido",
            "POST /api/v1/auth/reset-password", "público: busca el usuario solo dentro del prestamista del pedido",
            "GET /api/v1/prestamistas/{slug}", "público: solo la marca y el estado del prestamista, sin datos de negocio",
            "GET /api/v1/prestamistas/{slug}/logo", "público: solo el logo del prestamista del slug (MarcaTest)",
            "GET /api/v1/tls/permitido", "público: solo dice si un subdominio existe (ask del on-demand TLS)",
            "GET /api/v1/invitaciones/{token}", "público: el token es la credencial; en otro subdominio no existe (InvitacionesTest)",
            "POST /api/v1/invitaciones/{token}/aceptar", "público: el token es la credencial; en otro subdominio no existe (InvitacionesTest)");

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

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    private Fixture a;
    private Fixture b;

    /**
     * Datos de negocio de un prestamista: un cliente con su usuario del portal y un préstamo de 3 cuotas con la
     * primera pagada.
     */
    private record Fixture(OtroPrestamista prestamista, long clienteId, String documento, String email,
                           String tokenCliente, long prestamoId, long cuotaPagadaId, long cuotaImpagaId,
                           long pagoId) {

        String tokenAdmin() {
            return prestamista.token();
        }
    }

    @BeforeEach
    void dosPrestamistasConDatos() throws Exception {
        // Mismo usuario admin en los dos: la unicidad es por prestamista.
        String usernameAdmin = "admin-" + UUID.randomUUID().toString().substring(0, 8);
        a = cargar(datos.nuevoPrestamista(usernameAdmin));
        b = cargar(datos.nuevoPrestamista(usernameAdmin));
    }

    // ----- Clientes ---------------------------------------------------------------------------------------------

    @Test
    @Aisla("GET /api/v1/clientes/{id}")
    void verUnClienteDeOtro() throws Exception {
        rechazado(get("/api/v1/clientes/{id}", b.clienteId()).header("Authorization", a.tokenAdmin()));
    }

    @Test
    @Aisla("POST /api/v1/clientes/{id}/reenviar-acceso")
    void reenviarElAccesoDeUnClienteDeOtro() throws Exception {
        rechazado(post("/api/v1/clientes/{id}/reenviar-acceso", b.clienteId()).header("Authorization", a.tokenAdmin()));
    }

    @Test
    @Aisla("PUT /api/v1/clientes/{id}")
    void editarUnClienteDeOtro() throws Exception {
        rechazado(put("/api/v1/clientes/{id}", b.clienteId()).header("Authorization", a.tokenAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nombre":"Cambiado","apellido":"Por A","documento":"99999999","telefono":"1100000000"}
                        """));
    }

    @Test
    @Aisla("POST /api/v1/clientes/{id}/invitacion")
    void invitarAUnClienteDeOtro() throws Exception {
        rechazado(post("/api/v1/clientes/{id}/invitacion", b.clienteId()).header("Authorization", a.tokenAdmin()));
    }

    @Test
    @Aisla("GET /api/v1/clientes")
    void listarClientesSoloTraeLosPropios() throws Exception {
        JsonNode pagina = leer(get("/api/v1/clientes").param("size", "100"), a.tokenAdmin());
        assertThat(ids(pagina.get("content"))).containsExactly(a.clienteId());
    }

    @Test
    @Aisla("POST /api/v1/clientes")
    void darDeAltaUnClienteConElDocumentoYEmailDeUnoDeOtroNoChocaNiLoToca() throws Exception {
        String antes = snapshot(b);
        String body = """
                {"nombre":"Otro","apellido":"Cliente","documento":"%s","telefono":"1100000000","email":"%s"}
                """.formatted(b.documento(), b.email());
        mockMvc.perform(post("/api/v1/clientes").header("Authorization", a.tokenAdmin())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        assertThat(snapshot(b)).isEqualTo(antes);
    }

    // ----- Préstamos --------------------------------------------------------------------------------------------

    @Test
    @Aisla("POST /api/v1/prestamos")
    void crearUnPrestamoParaUnClienteDeOtro() throws Exception {
        String body = """
                {"clienteId":%d,"monto":1000,"tasaInteres":10,"plazo":2,"frecuencia":"SEMANAL","fechaInicio":"2030-01-07","diasGracia":0}
                """.formatted(b.clienteId());
        rechazado(post("/api/v1/prestamos").header("Authorization", a.tokenAdmin())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    @Aisla("GET /api/v1/prestamos/{id}")
    void verUnPrestamoDeOtro() throws Exception {
        rechazado(get("/api/v1/prestamos/{id}", b.prestamoId()).header("Authorization", a.tokenAdmin()));
    }

    @Test
    @Aisla("PATCH /api/v1/prestamos/{id}/cancelar")
    void cancelarUnPrestamoDeOtro() throws Exception {
        rechazado(patch("/api/v1/prestamos/{id}/cancelar", b.prestamoId()).header("Authorization", a.tokenAdmin()));
    }

    @Test
    @Aisla("GET /api/v1/prestamos")
    void listarYBuscarPrestamosSoloTraeLosPropios() throws Exception {
        JsonNode todos = leer(get("/api/v1/prestamos").param("estado", "TODOS").param("size", "100"), a.tokenAdmin());
        assertThat(ids(todos.get("content"))).containsExactly(a.prestamoId());

        JsonNode porDocumento = leer(get("/api/v1/prestamos").param("estado", "TODOS")
                .param("q", b.documento()), a.tokenAdmin());
        assertThat(porDocumento.get("content")).isEmpty();
    }

    // ----- Pagos ------------------------------------------------------------------------------------------------

    @Test
    @Aisla("POST /api/v1/cuotas/{cuotaId}/pagos")
    void pagarUnaCuotaDeOtro() throws Exception {
        rechazado(post("/api/v1/cuotas/{id}/pagos", b.cuotaImpagaId()).header("Authorization", a.tokenAdmin())
                .contentType(MediaType.APPLICATION_JSON).content("{\"medioPago\":\"EFECTIVO\"}"));
    }

    @Test
    @Aisla("POST /api/v1/pagos/{pagoId}/anular")
    void anularUnPagoDeOtro() throws Exception {
        rechazado(post("/api/v1/pagos/{id}/anular", b.pagoId()).header("Authorization", a.tokenAdmin())
                .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"intento cruzado\"}"));
    }

    @Test
    @Aisla("GET /api/v1/prestamos/{prestamoId}/pagos")
    void listarLosPagosDeUnPrestamoDeOtro() throws Exception {
        rechazado(get("/api/v1/prestamos/{id}/pagos", b.prestamoId()).header("Authorization", a.tokenAdmin()));
    }

    // ----- Reportes (SQL propio) --------------------------------------------------------------------------------

    @Test
    @Aisla("GET /api/v1/reportes/cobranza")
    @Aisla("GET /api/v1/reportes/contadores-prestamos")
    @Aisla("GET /api/v1/reportes/cobros-semanal")
    @Aisla("GET /api/v1/reportes/ganancias-mensuales")
    @Aisla("GET /api/v1/reportes/proximas-cuotas")
    void losReportesSoloSumanLoPropio() throws Exception {
        // A y B tienen lo mismo (1000 al 10 % en 3 cuotas, una pagada): si se mezclaran, todo daría el doble.
        JsonNode cobranza = leer(get("/api/v1/reportes/cobranza"), a.tokenAdmin());
        assertThat(cobranza.get("montoTotal").decimalValue()).isEqualByComparingTo("1100");
        assertThat(cobranza.get("cantidadPagadas").asInt()).isEqualTo(1);

        JsonNode contadores = leer(get("/api/v1/reportes/contadores-prestamos"), a.tokenAdmin());
        assertThat(contadores.get("ACTIVO").asLong()).isEqualTo(1);

        assertThat(sumar(leer(get("/api/v1/reportes/cobros-semanal").param("weeks", "4"), a.tokenAdmin()), "cobrado"))
                .isEqualByComparingTo("366.66");
        assertThat(sumar(leer(get("/api/v1/reportes/ganancias-mensuales"), a.tokenAdmin()), "bruto"))
                .isEqualByComparingTo("366.66");

        JsonNode proximas = leer(get("/api/v1/reportes/proximas-cuotas").param("limit", "50"), a.tokenAdmin());
        assertThat(ids(proximas, "cuotaId")).doesNotContain(b.cuotaImpagaId()).contains(a.cuotaImpagaId());
        assertThat(proximas).hasSize(2);
    }

    @Test
    @Aisla("GET /api/v1/reportes/atrasadas")
    void lasAtrasadasSoloTraenLasDelPrestamista() throws Exception {
        // La cuota impaga de A y la de B vencen hace 4 días: si se mezclaran, A vería dos préstamos y el doble.
        LocalDate vencida = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")).minusDays(4);
        for (Fixture f : List.of(a, b)) {
            jdbcTemplate.update("UPDATE cuotas SET fecha_vencimiento = ?, estado = 'EN_MORA' WHERE id = ?", vencida,
                    f.cuotaImpagaId());
            jdbcTemplate.update("UPDATE prestamos SET estado = 'EN_MORA' WHERE id = ?", f.prestamoId());
        }
        BigDecimal cuotaDeA = jdbcTemplate.queryForObject("SELECT monto FROM cuotas WHERE id = ?", BigDecimal.class,
                a.cuotaImpagaId());

        JsonNode atrasadas = leer(get("/api/v1/reportes/atrasadas"), a.tokenAdmin());
        assertThat(ids(atrasadas.at("/pagina/content"), "prestamoId")).containsExactly(a.prestamoId());
        assertThat(atrasadas.get("totalAtrasado").decimalValue()).isEqualByComparingTo(cuotaDeA);
    }

    // ----- Cuenta del usuario -----------------------------------------------------------------------------------

    @Test
    @Aisla("GET /api/v1/auth/perfil")
    void elPerfilEsElDelUsuarioDeSuPrestamista() throws Exception {
        JsonNode perfil = leer(get("/api/v1/auth/perfil"), a.tokenAdmin());
        assertThat(perfil.get("username").asText()).isEqualTo(a.prestamista().usernameAdmin());
        assertThat(perfil.get("rol").asText()).isEqualTo("ADMIN");

        JsonNode perfilCliente = leer(get("/api/v1/auth/perfil"), a.tokenCliente());
        assertThat(perfilCliente.get("documento").asText()).isEqualTo(a.documento());
    }

    @Test
    @Aisla("PATCH /api/v1/auth/cambiar-password")
    void cambiarLaContrasenaNoTocaAlUsuarioHomonimoDeOtroPrestamista() throws Exception {
        String antes = snapshot(b);
        mockMvc.perform(patch("/api/v1/auth/cambiar-password").header("Authorization", a.tokenAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"%s\",\"newPassword\":\"nueva-clave-123\"}"
                                .formatted(TestDatos.PASSWORD_ADMIN)))
                .andExpect(status().isOk());
        assertThat(snapshot(b)).isEqualTo(antes);
    }

    // ----- Configuración del prestamista ----------------------------------------------------------------------

    @Test
    @Aisla("GET /api/v1/configuracion")
    @Aisla("PUT /api/v1/configuracion")
    void cadaAdminVeYCambiaSoloLaConfiguracionDeSuPrestamista() throws Exception {
        String antes = snapshot(b);
        mockMvc.perform(put("/api/v1/configuracion").header("Authorization", a.tokenAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"montoMinimo":100,"montoMaximo":777,"tasaMinima":1,"tasaMaxima":50,"plazoMinimo":1,
                                 "plazoMaximo":10,"diasGraciaMaximo":5,"zonaHoraria":"America/Argentina/Buenos_Aires",
                                 "nombreVisible":"Préstamos A","firmaMails":"Firma A"}
                                """))
                .andExpect(status().isOk());
        assertThat(snapshot(b)).as("configuración de B").isEqualTo(antes);

        assertThat(leer(get("/api/v1/configuracion"), a.tokenAdmin()).get("montoMaximo").decimalValue())
                .isEqualByComparingTo("777");
        assertThat(leer(get("/api/v1/configuracion"), b.tokenAdmin()).get("montoMaximo").decimalValue())
                .isNotEqualByComparingTo("777");
    }

    // ----- Portal del cliente -----------------------------------------------------------------------------------

    @Test
    @Aisla("PUT /api/v1/configuracion/logo")
    @Aisla("DELETE /api/v1/configuracion/logo")
    @Aisla("GET /api/v1/marca")
    void cadaUsuarioVeYCambiaSoloLaMarcaDeSuPrestamista() throws Exception {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/v1/configuracion/logo")
                        .file(new MockMultipartFile("archivo", "b.png", "image/png", png))
                        .header("Authorization", b.tokenAdmin()))
                .andExpect(status().isOk());
        String antes = snapshot(b);

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/v1/configuracion/logo")
                        .file(new MockMultipartFile("archivo", "a.png", "image/png", png))
                        .header("Authorization", a.tokenAdmin()))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/configuracion/logo").header("Authorization", a.tokenAdmin()))
                .andExpect(status().isOk());
        assertThat(snapshot(b)).as("logo de B").isEqualTo(antes);

        assertThat(leer(get("/api/v1/marca"), a.tokenAdmin()).get("logo").isNull()).isTrue();
        assertThat(leer(get("/api/v1/marca"), a.tokenCliente()).get("logo").isNull()).as("el cliente ve la marca de A")
                .isTrue();
        assertThat(leer(get("/api/v1/marca"), b.tokenCliente()).get("logo").asText()).contains("/logo?v=");
    }

    @Test
    @Aisla("GET /api/v1/mi-prestamo/{id}")
    void elClienteNoVeUnPrestamoDeOtroPrestamista() throws Exception {
        rechazado(get("/api/v1/mi-prestamo/{id}", b.prestamoId()).header("Authorization", a.tokenCliente()));
    }

    @Test
    @Aisla("GET /api/v1/mi-prestamo")
    @Aisla("GET /api/v1/mis-cuotas")
    @Aisla("GET /api/v1/mi-historial")
    void elPortalSoloMuestraLoDelCliente() throws Exception {
        assertThat(ids(leer(get("/api/v1/mi-prestamo"), a.tokenCliente()))).containsExactly(a.prestamoId());
        assertThat(ids(leer(get("/api/v1/mis-cuotas"), a.tokenCliente())))
                .contains(a.cuotaImpagaId()).doesNotContain(b.cuotaImpagaId());
        assertThat(ids(leer(get("/api/v1/mi-historial").param("estado", "ACTIVO"), a.tokenCliente())))
                .containsExactly(a.prestamoId());
    }

    // ----- Cobertura --------------------------------------------------------------------------------------------

    @Test
    void todoEndpointTieneSuCasoDeAislamiento() {
        Set<String> registrados = new TreeSet<>();
        handlerMapping.getHandlerMethods().keySet().forEach(info ->
                info.getMethodsCondition().getMethods().forEach(metodo ->
                        info.getPatternValues().stream()
                                .filter(ruta -> ruta.startsWith("/api/"))
                                .forEach(ruta -> registrados.add(metodo.name() + " " + ruta))));

        Set<String> cubiertos = new TreeSet<>(PUBLICOS.keySet());
        for (Method test : getClass().getDeclaredMethods()) {
            Arrays.stream(test.getAnnotationsByType(Aisla.class)).forEach(caso -> cubiertos.add(caso.value()));
        }

        assertThat(registrados).as("endpoints de la API").isNotEmpty();
        assertThat(cubiertos)
                .as("Cada endpoint necesita un caso @Aisla en esta clase (ver el javadoc)")
                .containsAll(registrados);
        assertThat(registrados).as("casos @Aisla de endpoints que ya no existen").containsAll(cubiertos);
    }

    // ----- Ayudas -----------------------------------------------------------------------------------------------

    private Fixture cargar(OtroPrestamista prestamista) throws Exception {
        JsonNode prestamo = datos.crearPrestamo(prestamista.token(), 1000, 10, 3);
        long cuotaPagada = prestamo.at("/cuotas/0/id").asLong();
        long pagoId = datos.pagar(prestamista.token(), cuotaPagada).get("id").asLong();
        long clienteId = prestamo.get("clienteId").asLong();
        JsonNode cliente = leer(get("/api/v1/clientes/{id}", clienteId), prestamista.token());
        String email = cliente.get("email").asText();
        Usuario usuarioCliente = usuarioRepository.findByPrestamistaIdAndUsername(prestamista.id(), email).orElseThrow();
        String tokenCliente = "Bearer " + jwtTokenProvider.generateToken(email, Rol.CLIENTE, prestamista.id(),
                clienteId, false, usuarioCliente.getCredencialesVersion());
        return new Fixture(prestamista, clienteId, cliente.get("documento").asText(), email, tokenCliente,
                prestamo.get("id").asLong(), cuotaPagada, prestamo.at("/cuotas/1/id").asLong(), pagoId);
    }

    /** El intento sobre un recurso de B responde 404 y no cambia nada de B. */
    @Test
    @Aisla("GET /api/v1/plataforma/prestamistas")
    @Aisla("POST /api/v1/plataforma/prestamistas")
    @Aisla("PUT /api/v1/plataforma/prestamistas/{id}")
    @Aisla("POST /api/v1/plataforma/prestamistas/{id}/suspender")
    @Aisla("POST /api/v1/plataforma/prestamistas/{id}/reactivar")
    @Aisla("POST /api/v1/plataforma/prestamistas/{id}/reenviar-acceso")
    void unAdminDePrestamistaNoUsaElPanelDeLaPlataforma() throws Exception {
        String antes = snapshot(b) + prestamista(b);
        long idB = b.prestamista().id();
        for (RequestBuilder intento : List.of(
                get("/api/v1/plataforma/prestamistas").header("Authorization", a.tokenAdmin()),
                post("/api/v1/plataforma/prestamistas").header("Authorization", a.tokenAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"X\",\"slug\":\"x-intruso\",\"emailAdmin\":\"x@x.test\"}"),
                put("/api/v1/plataforma/prestamistas/{id}", idB).header("Authorization", a.tokenAdmin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Tomado\"}"),
                post("/api/v1/plataforma/prestamistas/{id}/suspender", idB).header("Authorization", a.tokenAdmin()),
                post("/api/v1/plataforma/prestamistas/{id}/reactivar", idB).header("Authorization", a.tokenAdmin()),
                post("/api/v1/plataforma/prestamistas/{id}/reenviar-acceso", idB)
                        .header("Authorization", a.tokenAdmin()))) {
            mockMvc.perform(intento).andExpect(status().isForbidden());
        }
        assertThat(snapshot(b) + prestamista(b)).as("B después de los intentos").isEqualTo(antes);
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM prestamistas WHERE slug = 'x-intruso'",
                Integer.class)).isZero();
    }

    private String prestamista(Fixture f) {
        return jdbcTemplate.queryForObject("SELECT x::text FROM prestamistas x WHERE id = ?", String.class,
                f.prestamista().id());
    }

    private void rechazado(RequestBuilder intento) throws Exception {
        String antes = snapshot(b);
        mockMvc.perform(intento).andExpect(status().isNotFound());
        assertThat(snapshot(b)).as("datos de B después del intento").isEqualTo(antes);
    }

    @Test
    void todaTablaConPrestamistaEstaCubierta() {
        List<String> conColumna = jdbcTemplate.queryForList("""
                SELECT table_name FROM information_schema.columns
                WHERE table_schema = 'public' AND column_name = 'prestamista_id' ORDER BY table_name
                """, String.class);
        assertThat(conColumna).as("tablas con prestamista_id: sumalas a TABLAS_CON_PRESTAMISTA")
                .containsExactlyInAnyOrderElementsOf(TABLAS_CON_PRESTAMISTA);

        List<String> sinRls = jdbcTemplate.queryForList("""
                SELECT c.relname FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
                WHERE n.nspname = 'public' AND c.relname = ANY (?::text[])
                  AND NOT (c.relrowsecurity AND c.relforcerowsecurity
                           AND EXISTS (SELECT 1 FROM pg_policy p WHERE p.polrelid = c.oid AND p.polname = 'prestamista_aislado'))
                """, String.class, "{" + String.join(",", TABLAS_CON_PRESTAMISTA) + "}");
        assertThat(sinRls).as("tablas sin RLS forzado ni política prestamista_aislado").isEmpty();
    }

    /** Todas las filas de B, como texto (el test corre en el contexto de plataforma: ve todo). */
    private String snapshot(Fixture f) {
        StringBuilder filas = new StringBuilder();
        for (String tabla : TABLAS_CON_PRESTAMISTA) {
            filas.append(tabla).append(':').append(jdbcTemplate.queryForObject(
                    "SELECT coalesce(string_agg(x::text, '|' ORDER BY x::text), '') FROM " + tabla
                            + " x WHERE prestamista_id = ?", String.class, f.prestamista().id())).append('\n');
        }
        return filas.toString();
    }

    private JsonNode leer(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder pedido,
                          String token) throws Exception {
        String respuesta = mockMvc.perform(pedido.header("Authorization", token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("data");
    }

    private static List<Long> ids(JsonNode filas) {
        return ids(filas, "id");
    }

    private static List<Long> ids(JsonNode filas, String campo) {
        List<Long> ids = new ArrayList<>();
        filas.forEach(fila -> ids.add(fila.get(campo).asLong()));
        return ids;
    }

    private static java.math.BigDecimal sumar(JsonNode filas, String campo) {
        java.math.BigDecimal total = java.math.BigDecimal.ZERO;
        for (JsonNode fila : filas) {
            total = total.add(fila.get(campo).decimalValue());
        }
        return total;
    }

    /** Endpoint ({@code "MÉTODO /ruta"}) que el test cubre. */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    @Repeatable(Aislas.class)
    @interface Aisla {
        String value();
    }

    /** Contenedor de {@link Aisla}. */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    @interface Aislas {
        Aisla[] value();
    }
}
