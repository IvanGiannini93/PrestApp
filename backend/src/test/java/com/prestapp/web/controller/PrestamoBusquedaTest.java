package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestTokens;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Búsqueda de préstamos en el servidor (no solo en la página visible).
 */
@IntegrationTest
class PrestamoBusquedaTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestTokens tokens;

    @Autowired
    private TestDatos datos;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmailService emailService;

    @Test
    void buscarPorDocumentoEncuentraUnPrestamoFueraDeLaPrimeraPagina() throws Exception {
        JsonNode buscado = datos.crearPrestamo(1000, 10, 2);
        for (int i = 0; i < 3; i++) {
            datos.crearPrestamo(1000, 10, 2);
        }
        String documento = documentoDe(buscado);

        // Sin filtro, con páginas de 2, el primero creado no está en la primera página (orden: más nuevo primero).
        JsonNode primeraPagina = listar("estado=ACTIVO&page=0&size=2");
        assertThat(primeraPagina.findValuesAsText("id")).doesNotContain(buscado.get("id").asText());

        JsonNode resultado = listar("estado=ACTIVO&page=0&size=2&documento=" + documento.substring(2, 7));
        assertThat(resultado.get("content")).hasSize(1);
        assertThat(resultado.at("/content/0/id").asLong()).isEqualTo(buscado.get("id").asLong());
    }

    @Test
    void buscaPorNombreYApellidoSinDistinguirMayusculasYEnTodosLosEstados() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 2);
        String documento = documentoDe(prestamo);

        JsonNode resultado = listar("estado=TODOS&nombre=tEsT&apellido=DATOS&documento=" + documento);
        assertThat(resultado.get("content")).hasSize(1);

        assertThat(listar("estado=COMPLETADO&documento=" + documento).get("content")).isEmpty();
    }

    @Test
    void losComodinesQueEscribeElUsuarioSeBuscanComoTexto() throws Exception {
        datos.crearPrestamo(1000, 10, 2);

        assertThat(listar("estado=TODOS&nombre=%25").get("content")).isEmpty();
        assertThat(listar("estado=TODOS&documento=_").get("content")).isEmpty();
    }

    private String documentoDe(JsonNode prestamo) {
        return prestamo.get("clienteDocumento").asText();
    }

    private JsonNode listar(String query) throws Exception {
        String respuesta = mockMvc.perform(get("/api/v1/prestamos?" + query).header("Authorization", tokens.admin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("data");
    }
}
