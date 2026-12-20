package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Búsqueda de préstamos (B6): un solo término sobre nombre, apellido, razón social o documento del cliente, sin
 * distinguir tildes ni mayúsculas.
 */
@IntegrationTest
class BusquedaPrestamosTest {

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
    private long maria;
    private long nunez;
    private long almacen;

    @BeforeEach
    void tresClientes() throws Exception {
        a = datos.nuevoPrestamista();
        maria = prestamoDe("María José", "López", null, "30111222");
        nunez = prestamoDe("Iván", "Núñez", null, "27333444");
        almacen = prestamoDe("Pedro", "Gómez", "Almacén Don José", "20555666");
    }

    @Test
    void sinTildesNiMayusculasEncuentraAlCliente() throws Exception {
        assertThat(buscar("maria")).containsExactly(maria);
        assertThat(buscar("MARÍA")).containsExactly(maria);
        assertThat(buscar("nunez")).containsExactly(nunez);
        assertThat(buscar("ivan nuñez")).containsExactly(nunez);
    }

    @Test
    void buscaEnNombreYApellidoJuntosYEnLaRazonSocial() throws Exception {
        assertThat(buscar("maria jose lopez")).containsExactly(maria);
        assertThat(buscar("  José   López ")).containsExactly(maria);
        assertThat(buscar("almacen")).containsExactly(almacen);
        assertThat(buscar("jose")).containsExactlyInAnyOrder(maria, almacen);
    }

    @Test
    void elDocumentoSeEncuentraConOSinPuntos() throws Exception {
        assertThat(buscar("27.333.444")).containsExactly(nunez);
        assertThat(buscar("333")).containsExactly(nunez);
    }

    @Test
    void unDocumentoConLetrasSeEncuentraPorCualquierParte() throws Exception {
        long pasaporte = prestamoDe("Ana", "Pérez", null, "AB123456");
        long otro = prestamoDe("Luis", "Paz", null, "AB123499");

        assertThat(buscar("ab1234")).containsExactlyInAnyOrder(pasaporte, otro);
        // El conteo usa el mismo filtro que el contenido: si no, la paginación miente. Con páginas de 1 la primera
        // está llena y Spring corre la consulta de conteo (con una página incompleta la deduce del contenido).
        String respuesta = mockMvc.perform(get("/api/v1/prestamos").param("estado", "TODOS").param("q", "ab1234")
                        .param("size", "1").header("Authorization", a.token()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(respuesta).at("/data/totalElements").asLong()).isEqualTo(2);
    }

    @Test
    void encuentraFueraDeLaPrimeraPaginaYRespetaElEstado() throws Exception {
        for (int i = 0; i < 3; i++) {
            datos.crearPrestamo(a.token(), 1000, 10, 2);
        }
        // Con páginas de 2 y del más nuevo al más viejo, el de María no está en la primera página sin filtro.
        assertThat(ids(pagina("estado=ACTIVO&page=0&size=2"))).doesNotContain(maria);

        assertThat(ids(pagina("estado=ACTIVO&page=0&size=2&q=lopez"))).containsExactly(maria);
        assertThat(ids(pagina("estado=COMPLETADO&q=lopez"))).isEmpty();
    }

    @Test
    void losComodinesSeBuscanLiteralmente() throws Exception {
        assertThat(buscar("%")).isEmpty();
        assertThat(buscar("_")).isEmpty();
    }

    @Test
    void laBusquedaSeCombinaConElOrdenPorVencimiento() throws Exception {
        String respuesta = mockMvc.perform(get("/api/v1/prestamos").param("estado", "TODOS").param("q", "jose")
                        .param("orden", "VENCIMIENTO").header("Authorization", a.token()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(ids(objectMapper.readTree(respuesta).at("/data/content"))).containsExactlyInAnyOrder(maria, almacen);
    }

    // ----- Ayudas -----------------------------------------------------------------------------------------------

    private long prestamoDe(String nombre, String apellido, String razonSocial, String documento) throws Exception {
        JsonNode prestamo = datos.crearPrestamo(a.token(), 1000, 10, 2);
        jdbcTemplate.update("UPDATE clientes SET nombre = ?, apellido = ?, razon_social = ?, documento = ? WHERE id = ?",
                nombre, apellido, razonSocial, documento, prestamo.get("clienteId").asLong());
        return prestamo.get("id").asLong();
    }

    private List<Long> buscar(String termino) throws Exception {
        String respuesta = mockMvc.perform(get("/api/v1/prestamos").param("estado", "TODOS").param("q", termino)
                        .header("Authorization", a.token()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return ids(objectMapper.readTree(respuesta).at("/data/content"));
    }

    private JsonNode pagina(String query) throws Exception {
        String respuesta = mockMvc.perform(get("/api/v1/prestamos?" + query).header("Authorization", a.token()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).at("/data/content");
    }

    private static List<Long> ids(JsonNode filas) {
        List<Long> ids = new ArrayList<>();
        filas.forEach(f -> ids.add(f.get("id").asLong()));
        return ids;
    }
}
