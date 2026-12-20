package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import com.prestapp.application.port.Mail;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Clientes (B8): edición de sus datos, email opcional y estado del acceso al portal (sin invitar, invitado, activo).
 */
@IntegrationTest
class ClienteEdicionTest {

    @MockBean
    private EmailService emailService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestDatos datos;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private OtroPrestamista a;

    @BeforeEach
    void unPrestamista() {
        a = datos.nuevoPrestamista();
    }

    @Test
    void editarCambiaLosDatosYElUsuarioDelPortalSigueAlEmail() throws Exception {
        String unico = unico();
        long id = alta(cliente("Juan", "Pérez", "D" + unico, "juan-" + unico + "@test.com"));

        String nuevoEmail = "juan.perez-" + unico + "@test.com";
        editar(id, cliente("Juan Carlos", "Pérez", "D" + unico, nuevoEmail))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nombreCompleto").value("Juan Carlos Pérez"))
                .andExpect(jsonPath("$.data.email").value(nuevoEmail));

        assertThat(usuarioDe(id)).isEqualTo(nuevoEmail);
    }

    @Test
    void elDocumentoOElEmailDeOtroClienteSeRechazan() throws Exception {
        String u1 = unico();
        String u2 = unico();
        alta(cliente("Ana", "Uno", "D" + u1, "ana-" + u1 + "@test.com"));
        long id = alta(cliente("Beto", "Dos", "D" + u2, "beto-" + u2 + "@test.com"));

        editar(id, cliente("Beto", "Dos", "D" + u1, "beto-" + u2 + "@test.com")).andExpect(status().isConflict());
        editar(id, cliente("Beto", "Dos", "D" + u2, "ana-" + u1 + "@test.com")).andExpect(status().isConflict());
        // Con sus propios datos no choca consigo mismo.
        editar(id, cliente("Beto", "Dos", "D" + u2, "beto-" + u2 + "@test.com")).andExpect(status().isOk());
    }

    @Test
    void sinEmailNoSeMandaNadaEntraConSuDocumentoYQuedaSinInvitar() throws Exception {
        String documento = "D" + unico();
        long id = alta(cliente("Sin", "Mail", documento, null));

        assertThat(usuarioDe(id)).isEqualTo(documento);
        JsonNode ficha = leer("/api/v1/clientes/" + id);
        assertThat(ficha.get("email").isNull()).isTrue();
        assertThat(ficha.get("acceso").asText()).isEqualTo("SIN_INVITAR");

        mockMvc.perform(post("/api/v1/clientes/{id}/reenviar-acceso", id).header("Authorization", a.token()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/clientes/{id}/invitacion", id).header("Authorization", a.token()))
                .andExpect(status().isCreated());
        assertThat(leer("/api/v1/clientes/" + id).get("acceso").asText()).isEqualTo("INVITADO");
    }

    @Test
    void conEmailQuedaInvitadoYAlEntrarPasaAYaEntro() throws Exception {
        String unico = unico();
        String email = "activo-" + unico + "@test.com";
        long id = alta(cliente("Ac", "Tivo", "D" + unico, email));

        ArgumentCaptor<Mail> mail = ArgumentCaptor.forClass(Mail.class);
        verify(emailService, atLeast(1)).enviarDespuesDelCommit(mail.capture());
        assertThat(mail.getAllValues()).anyMatch(m -> email.equals(m.destino()));
        assertThat(leer("/api/v1/clientes/" + id).get("acceso").asText()).isEqualTo("INVITADO");

        jdbcTemplate.update("UPDATE usuarios SET ultimo_acceso = now() WHERE cliente_id = ?", id);
        JsonNode lista = leer("/api/v1/clientes?size=100").get("content");
        JsonNode fila = null;
        for (JsonNode c : lista) {
            if (c.get("id").asLong() == id) {
                fila = c;
            }
        }
        assertThat(fila).isNotNull();
        assertThat(fila.get("acceso").asText()).isEqualTo("YA_ENTRO");
        assertThat(fila.get("ultimoAcceso").isNull()).isFalse();
    }

    @Test
    void agregarleEmailAUnClienteSinEmailLoPasaAEntrarConElEmail() throws Exception {
        String unico = unico();
        long id = alta(cliente("Pasa", "Amail", "D" + unico, null));
        String email = "pasa-" + unico + "@test.com";

        editar(id, cliente("Pasa", "Amail", "D" + unico, email)).andExpect(status().isOk());

        assertThat(usuarioDe(id)).isEqualTo(email);
        mockMvc.perform(post("/api/v1/clientes/{id}/reenviar-acceso", id).header("Authorization", a.token()))
                .andExpect(status().isOk());
    }

    // ----- Ayudas -----------------------------------------------------------------------------------------------

    private static String unico() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private static String cliente(String nombre, String apellido, String documento, String email) {
        return """
                {"nombre":"%s","apellido":"%s","documento":"%s","telefono":"1100000000"%s}
                """.formatted(nombre, apellido, documento, email == null ? "" : ",\"email\":\"" + email + "\"");
    }

    private long alta(String body) throws Exception {
        String respuesta = mockMvc.perform(post("/api/v1/clientes").header("Authorization", a.token())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).at("/data/id").asLong();
    }

    private ResultActions editar(long id, String body) throws Exception {
        return mockMvc.perform(put("/api/v1/clientes/{id}", id).header("Authorization", a.token())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private JsonNode leer(String url) throws Exception {
        String respuesta = mockMvc.perform(get(url).header("Authorization", a.token()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("data");
    }

    private String usuarioDe(long clienteId) {
        return jdbcTemplate.queryForObject("SELECT username FROM usuarios WHERE cliente_id = ?", String.class,
                clienteId);
    }
}
