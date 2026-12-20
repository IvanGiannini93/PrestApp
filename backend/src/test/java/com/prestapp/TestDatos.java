package com.prestapp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.application.service.ConfiguracionPrestamistas;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.PrestamistaRepository;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.infrastructure.security.JwtTokenProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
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
 * <p>
 * Por defecto, como admin del prestamista inicial; {@link #nuevoPrestamista()} da un prestamista nuevo (sin datos)
 * con el token de su admin, y los métodos con token crean como ese admin.
 * </p>
 * Los tests que lo usan deben mockear {@code EmailService} (el alta de cliente manda un mail).
 */
@Component
public class TestDatos {

    /** Prestamista que crea la migración V20 (el primero, id 1): el de los admins de los tests. */
    public static final long PRESTAMISTA_INICIAL = 1L;

    /** Contraseña de los admins de {@link #nuevoPrestamista()}. */
    public static final String PASSWORD_ADMIN = "clave-admin-test";

    /**
     * Prestamista creado para un test.
     *
     * @param id            ID del prestamista
     * @param usernameAdmin usuario de su admin (contraseña {@link #PASSWORD_ADMIN})
     * @param token         header {@code Authorization} de su admin
     */
    public record OtroPrestamista(long id, String usernameAdmin, String token) {
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TestTokens tokens;

    @Autowired
    private PrestamistaRepository prestamistaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ConfiguracionPrestamistas configuraciones;

    /**
     * Crea un prestamista nuevo, sin datos, con un admin y la configuración por defecto (la plantilla {@code app.*}).
     * Necesita el contexto de plataforma ({@code @IntegrationTest} lo abre por defecto).
     *
     * @return prestamista y token de su admin
     */
    public OtroPrestamista nuevoPrestamista() {
        return nuevoPrestamista("admin-" + UUID.randomUUID().toString().substring(0, 8));
    }

    /**
     * Como {@link #nuevoPrestamista()}, con el usuario del admin elegido (la unicidad es por prestamista: puede
     * repetir el de otro).
     *
     * @param usernameAdmin usuario del admin
     * @return prestamista y token de su admin
     */
    public OtroPrestamista nuevoPrestamista(String usernameAdmin) {
        String unico = UUID.randomUUID().toString().substring(0, 8);
        long id = prestamistaRepository.save(Prestamista.builder()
                .nombre("Prestamista " + unico).slug("p-" + unico).build()).getId();
        configuraciones.crearPorDefecto(id);
        Usuario admin = usuarioRepository.save(Usuario.builder()
                .prestamistaId(id).username(usernameAdmin).password(passwordEncoder.encode(PASSWORD_ADMIN)).rol(Rol.ADMIN)
                .build());
        String token = jwtTokenProvider.generateToken(admin.getUsername(), Rol.ADMIN, id, null, false,
                admin.getCredencialesVersion());
        return new OtroPrestamista(id, usernameAdmin, "Bearer " + token);
    }

    /**
     * Token del usuario de un cliente (sin pasar por el login).
     *
     * @param prestamistaId prestamista del cliente
     * @param clienteId     cliente
     * @return header {@code Authorization} del cliente
     */
    public String tokenCliente(long prestamistaId, long clienteId) {
        Usuario usuario = usuarioRepository.findByPrestamistaIdAndClienteId(prestamistaId, clienteId).orElseThrow();
        return "Bearer " + jwtTokenProvider.generateToken(usuario.getUsername(), Rol.CLIENTE, prestamistaId, clienteId,
                false, usuario.getCredencialesVersion());
    }

    /**
     * Crea un cliente nuevo.
     *
     * @return ID del cliente
     */
    public long crearCliente() throws Exception {
        return crearCliente(tokens.admin());
    }

    /**
     * Crea un cliente nuevo como el admin del token.
     *
     * @param token header {@code Authorization} del admin
     * @return ID del cliente
     */
    public long crearCliente(String token) throws Exception {
        String unico = UUID.randomUUID().toString().substring(0, 8);
        String body = """
                {"nombre":"Test","apellido":"Datos","documento":"%s","telefono":"1100000000","email":"td-%s@test.com"}
                """.formatted(unico, unico);
        return enviar(token, "/api/v1/clientes", body).at("/data/id").asLong();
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
        return crearPrestamo(tokens.admin(), monto, tasa, cuotas);
    }

    /**
     * Como {@link #crearPrestamo(int, int, int)}, como el admin del token.
     *
     * @param token  header {@code Authorization} del admin
     * @param monto  capital
     * @param tasa   tasa de interés en porcentaje
     * @param cuotas cantidad de cuotas
     * @return préstamo creado (campo {@code data} de la respuesta), con sus cuotas
     */
    public JsonNode crearPrestamo(String token, int monto, int tasa, int cuotas) throws Exception {
        LocalDate inicio = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")).plusDays(7);
        String body = """
                {"clienteId":%d,"monto":%d,"tasaInteres":%d,"plazo":%d,"frecuencia":"SEMANAL","fechaInicio":"%s","diasGracia":0}
                """.formatted(crearCliente(token), monto, tasa, cuotas, inicio);
        return enviar(token, "/api/v1/prestamos", body).get("data");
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
        return pagar(tokens.admin(), cuotaId);
    }

    /**
     * Paga una cuota en efectivo como el admin del token.
     *
     * @param token   header {@code Authorization} del admin
     * @param cuotaId ID de la cuota
     * @return pago registrado (campo {@code data} de la respuesta)
     */
    public JsonNode pagar(String token, long cuotaId) throws Exception {
        return enviar(token, "/api/v1/cuotas/" + cuotaId + "/pagos", "{\"medioPago\":\"EFECTIVO\"}").get("data");
    }

    private JsonNode enviar(String token, String url, String body) throws Exception {
        String respuesta = mockMvc.perform(post(url)
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta);
    }
}
