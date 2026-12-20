package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Marca del prestamista (B2): color en la configuración y logo, que ven el login, el panel y el portal.
 */
@IntegrationTest
class MarcaTest {

    /** Cabecera de un PNG: alcanza para que se reconozca por su firma. */
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D, 'I', 'H', 'D', 'R'};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F'};
    private static final byte[] WEBP = "RIFF\0\0\0\0WEBPVP8 ".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] SVG = "<svg xmlns='http://www.w3.org/2000/svg'><script>alert(1)</script></svg>"
            .getBytes(StandardCharsets.UTF_8);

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
    private String slugA;

    @BeforeEach
    void unPrestamista() {
        a = datos.nuevoPrestamista();
        slugA = jdbcTemplate.queryForObject("SELECT slug FROM prestamistas WHERE id = ?", String.class, a.id());
    }

    @Test
    void sinLogoLaMarcaTraeNombreYColorPorDefecto() throws Exception {
        mockMvc.perform(get("/api/v1/marca").header("Authorization", a.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slug").value(slugA))
                .andExpect(jsonPath("$.data.nombre").isNotEmpty())
                .andExpect(jsonPath("$.data.color").value("VERDE"))
                .andExpect(jsonPath("$.data.logo").doesNotExist());
        mockMvc.perform(get("/api/v1/prestamistas/{slug}/logo", slugA)).andExpect(status().isNotFound());
    }

    @Test
    void elColorElegidoSeVeEnElLoginYEnLaMarca() throws Exception {
        JsonNode configuracion = leer(mockMvc.perform(get("/api/v1/configuracion").header("Authorization", a.token())));
        ((ObjectNode) configuracion).put("colorMarca", "VIOLETA");
        mockMvc.perform(put("/api/v1/configuracion").header("Authorization", a.token())
                        .contentType(MediaType.APPLICATION_JSON).content(configuracion.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.colorMarca").value("VIOLETA"));

        mockMvc.perform(get("/api/v1/prestamistas/{slug}", slugA)).andExpect(jsonPath("$.data.color").value("VIOLETA"));
        mockMvc.perform(get("/api/v1/marca").header("Authorization", a.token()))
                .andExpect(jsonPath("$.data.color").value("VIOLETA"));
    }

    @Test
    void sinColorEnElPedidoQuedaElQueTenia() throws Exception {
        JsonNode configuracion = leer(mockMvc.perform(get("/api/v1/configuracion").header("Authorization", a.token())));
        ((ObjectNode) configuracion).put("colorMarca", "AZUL");
        mockMvc.perform(put("/api/v1/configuracion").header("Authorization", a.token())
                .contentType(MediaType.APPLICATION_JSON).content(configuracion.toString())).andExpect(status().isOk());

        ((ObjectNode) configuracion).remove("colorMarca");
        mockMvc.perform(put("/api/v1/configuracion").header("Authorization", a.token())
                        .contentType(MediaType.APPLICATION_JSON).content(configuracion.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.colorMarca").value("AZUL"));
    }

    @Test
    void unColorQueNoEstaEnLaPaletaSeRechaza() throws Exception {
        JsonNode configuracion = leer(mockMvc.perform(get("/api/v1/configuracion").header("Authorization", a.token())));
        ((ObjectNode) configuracion).put("colorMarca", "FUCSIA");
        mockMvc.perform(put("/api/v1/configuracion").header("Authorization", a.token())
                        .contentType(MediaType.APPLICATION_JSON).content(configuracion.toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void elLogoSeSubeSeSirveSinSesionYSeQuita() throws Exception {
        subir(PNG).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.logo", startsWith("/api/v1/prestamistas/" + slugA + "/logo?v=")));

        String url = leer(mockMvc.perform(get("/api/v1/prestamistas/{slug}", slugA))).get("logo").asText();
        mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(PNG))
                .andExpect(header().string("Cache-Control", containsString("max-age=31536000")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        mockMvc.perform(delete("/api/v1/configuracion/logo").header("Authorization", a.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.logo").doesNotExist());
        mockMvc.perform(get(url)).andExpect(status().isNotFound());
    }

    @Test
    void reemplazarElLogoCambiaSuUrlYSuTipo() throws Exception {
        String primera = leer(subir(PNG)).get("logo").asText();
        Thread.sleep(5);
        String segunda = leer(subir(JPEG)).get("logo").asText();

        assertThat(segunda).isNotEqualTo(primera);
        mockMvc.perform(get(segunda)).andExpect(content().contentType("image/jpeg")).andExpect(content().bytes(JPEG));
        subir(WEBP).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/prestamistas/{slug}/logo", slugA)).andExpect(content().contentType("image/webp"));
    }

    @Test
    void soloSeAceptanImagenesPngJpgOWebpDeHasta200Kb() throws Exception {
        subir(SVG).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El logo tiene que ser una imagen PNG, JPG o WebP"));
        subir("hola".getBytes(StandardCharsets.UTF_8)).andExpect(status().isBadRequest());
        subir(new byte[0]).andExpect(status().isBadRequest());

        byte[] grande = Arrays.copyOf(PNG, 200 * 1024 + 1);
        subir(grande).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El logo no puede superar los 200 KB"));
        mockMvc.perform(get("/api/v1/prestamistas/{slug}/logo", slugA)).andExpect(status().isNotFound());

        // Sin la parte "archivo": 400, no 500.
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/v1/configuracion/logo").header("Authorization", a.token()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sinSesionNoSePuedeCambiarElLogo() throws Exception {
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/v1/configuracion/logo")
                        .file(new MockMultipartFile("archivo", "logo.png", "image/png", PNG)))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/marca")).andExpect(status().isUnauthorized());
    }

    private ResultActions subir(byte[] contenido) throws Exception {
        return mockMvc.perform(multipart(HttpMethod.PUT, "/api/v1/configuracion/logo")
                .file(new MockMultipartFile("archivo", "logo", "image/png", contenido))
                .header("Authorization", a.token()));
    }

    private JsonNode leer(ResultActions pedido) throws Exception {
        return objectMapper.readTree(pedido.andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .get("data");
    }
}
