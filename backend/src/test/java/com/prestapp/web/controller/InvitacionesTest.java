package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import com.prestapp.TestTokens;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Invitaciones de clientes por enlace: un solo uso, vencimiento y atadas a su prestamista (dominio base de los tests:
 * {@code prestapp.test}; el prestamista de V20 es {@code inicial}).
 */
@IntegrationTest
class InvitacionesTest {

    private static final Pattern ENLACE = Pattern.compile("https://([a-z0-9-]+)\\.prestapp\\.test/invitacion/([A-Za-z0-9_-]+)");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestDatos datos;

    @Autowired
    private TestTokens tokens;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionTemplate transaccion;

    @MockBean
    private EmailService emailService;

    @Test
    void laInvitacionDiceDeQuePrestamistaEsAbreLaSesionYSirveUnaSolaVez() throws Exception {
        long clienteId = datos.crearCliente();
        String token = generar(tokens.admin(), clienteId, "inicial");

        ver(token, "inicial.prestapp.test").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.prestamistaSlug").value("inicial"))
                .andExpect(jsonPath("$.data.prestamistaNombre").isNotEmpty())
                .andExpect(jsonPath("$.data.username").value(org.hamcrest.Matchers.startsWith("td-")));
        ver(token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.prestamistaSlug").value("inicial"));

        JsonNode sesion = json(aceptar(token, "inicial.prestapp.test", "clave-elegida")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(sesion.at("/data/rol").asText()).isEqualTo("CLIENTE");
        assertThat(sesion.at("/data/debeCambiarPassword").asBoolean()).isFalse();
        mockMvc.perform(get("/api/v1/mi-prestamo").header("Authorization", "Bearer " + sesion.at("/data/token").asText()))
                .andExpect(status().isOk());

        String username = sesion.at("/data/username").asText();
        mockMvc.perform(post("/api/v1/auth/login").header("Host", "inicial.prestapp.test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"clave-elegida\"}".formatted(username)))
                .andExpect(status().isOk());

        aceptar(token, "inicial.prestapp.test", "otra-clave").andExpect(status().isNotFound());
        ver(token, "inicial.prestapp.test").andExpect(status().isNotFound());
    }

    @Test
    void unaInvitacionNoSirveEnElSubdominioDeOtroPrestamista() throws Exception {
        OtroPrestamista otro = datos.nuevoPrestamista();
        String slugOtro = slug(otro.id());
        long clienteDelOtro = datos.crearCliente(otro.token());
        String token = generar(otro.token(), clienteDelOtro, slugOtro);

        ver(token, "inicial.prestapp.test").andExpect(status().isNotFound());
        aceptar(token, "inicial.prestapp.test", "clave-elegida").andExpect(status().isNotFound());

        ver(token, slugOtro + ".prestapp.test").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.prestamistaSlug").value(slugOtro));
        aceptar(token, slugOtro + ".prestapp.test", "clave-elegida").andExpect(status().isOk());
    }

    @Test
    void unaInvitacionVencidaReemplazadaOInventadaNoSirve() throws Exception {
        long clienteId = datos.crearCliente();
        String vieja = generar(tokens.admin(), clienteId, "inicial");
        String nueva = generar(tokens.admin(), clienteId, "inicial");

        ver(vieja, null).andExpect(status().isNotFound());
        ver(nueva, null).andExpect(status().isOk());

        transaccion.executeWithoutResult(estado -> {
            jdbcTemplate.queryForObject("SELECT set_config('app.prestamista_id', '0', true)", String.class);
            jdbcTemplate.update("UPDATE invitaciones SET expira_en = expira_en - INTERVAL '30 days' WHERE cliente_id = ?",
                    clienteId);
        });
        ver(nueva, null).andExpect(status().isNotFound());
        aceptar(nueva, null, "clave-elegida").andExpect(status().isNotFound());

        ver("no-existe", null).andExpect(status().isNotFound());
    }

    @Test
    void conElPrestamistaSuspendidoNoSeAceptaYLaContrasenaSeValida() throws Exception {
        OtroPrestamista otro = datos.nuevoPrestamista();
        String token = generar(otro.token(), datos.crearCliente(otro.token()), slug(otro.id()));

        aceptar(token, null, "123").andExpect(status().isBadRequest());

        jdbcTemplate.update("UPDATE prestamistas SET estado = 'SUSPENDIDO' WHERE id = ?", otro.id());
        aceptar(token, null, "clave-elegida").andExpect(status().isForbidden());
    }

    @Test
    void elMailDeAccesoTraeUnaInvitacionQueFunciona() throws Exception {
        long clienteId = datos.crearCliente();

        ArgumentCaptor<Mail> mail = ArgumentCaptor.forClass(Mail.class);
        verify(emailService, atLeastOnce()).enviarDespuesDelCommit(mail.capture());
        String email = json(mockMvc.perform(get("/api/v1/clientes/{id}", clienteId).header("Authorization", tokens.admin()))
                .andReturn().getResponse().getContentAsString()).at("/data/email").asText();
        String cuerpo = mail.getAllValues().stream().filter(m -> email.equals(m.destino()))
                .reduce((anterior, ultimo) -> ultimo).orElseThrow().cuerpo();
        Matcher enlace = ENLACE.matcher(cuerpo);
        assertThat(enlace.find()).as("el mail trae el enlace de invitación").isTrue();
        assertThat(enlace.group(1)).isEqualTo("inicial");
        assertThat(cuerpo).as("un solo camino: la invitación, sin contraseña").doesNotContain("Contraseña");

        aceptar(enlace.group(2), "inicial.prestapp.test", "clave-elegida").andExpect(status().isOk());
    }

    private String generar(String tokenAdmin, long clienteId, String slugEsperado) throws Exception {
        String url = json(mockMvc.perform(post("/api/v1/clientes/{id}/invitacion", clienteId)
                        .header("Authorization", tokenAdmin))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.expiraEn").isNotEmpty())
                .andReturn().getResponse().getContentAsString()).at("/data/url").asText();
        Matcher m = ENLACE.matcher(url);
        assertThat(m.matches()).as("enlace " + url).isTrue();
        assertThat(m.group(1)).isEqualTo(slugEsperado);
        return m.group(2);
    }

    private ResultActions ver(String token, String host) throws Exception {
        return mockMvc.perform(conHost(get("/api/v1/invitaciones/{token}", token), host));
    }

    private ResultActions aceptar(String token, String host, String password) throws Exception {
        return mockMvc.perform(conHost(post("/api/v1/invitaciones/{token}/aceptar", token), host)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"%s\"}".formatted(password)));
    }

    private static MockHttpServletRequestBuilder conHost(MockHttpServletRequestBuilder pedido, String host) {
        return host == null ? pedido : pedido.header("Host", host);
    }

    private String slug(long prestamistaId) {
        return jdbcTemplate.queryForObject("SELECT slug FROM prestamistas WHERE id = ?", String.class, prestamistaId);
    }

    private JsonNode json(String contenido) throws Exception {
        return objectMapper.readTree(contenido);
    }
}
