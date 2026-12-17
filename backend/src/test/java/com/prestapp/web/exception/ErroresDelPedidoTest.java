package com.prestapp.web.exception;

import com.prestapp.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Un pedido mal armado por el cliente responde 4xx con un mensaje en español, nunca 500.
 */
@IntegrationTest
class ErroresDelPedidoTest {

    private static final String LOGIN = "/api/v1/auth/login";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void jsonMalFormadoResponde400() throws Exception {
        mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON).content("{\"username\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El cuerpo del pedido no es válido"));
    }

    @Test
    void cuerpoVacioResponde400() throws Exception {
        mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El cuerpo del pedido no es válido"));
    }

    @Test
    void cuerpoQueNoEsUtf8Responde400() throws Exception {
        byte[] latin1 = "{\"username\":\"García\",\"password\":\"x\"}".getBytes(StandardCharsets.ISO_8859_1);
        mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON).content(latin1))
                .andExpect(status().isBadRequest());
    }

    @Test
    void metodoNoPermitidoResponde405() throws Exception {
        mockMvc.perform(delete(LOGIN))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("Método no permitido"));
    }

    @Test
    void contentTypeNoSoportadoResponde415() throws Exception {
        mockMvc.perform(post(LOGIN).contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.message").value("Tipo de contenido no soportado"));
    }
}
