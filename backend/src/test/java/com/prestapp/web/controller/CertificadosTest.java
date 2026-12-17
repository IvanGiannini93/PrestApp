package com.prestapp.web.controller;

import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Endpoint {@code ask} del on-demand TLS de Caddy: solo el dominio base, el panel y los subdominios de prestamistas
 * existentes consiguen certificado (dominio base de los tests: {@code prestapp.test}).
 */
@IntegrationTest
class CertificadosTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestDatos datos;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void permiteElDominioBaseElPanelYLosPrestamistasExistentesAunqueEstenSuspendidos() throws Exception {
        OtroPrestamista prestamista = datos.nuevoPrestamista();
        String slug = jdbcTemplate.queryForObject("SELECT slug FROM prestamistas WHERE id = ?", String.class,
                prestamista.id());

        pedir("prestapp.test").andExpect(status().isOk());
        pedir("admin.prestapp.test").andExpect(status().isOk());
        pedir(slug + ".prestapp.test").andExpect(status().isOk());
        pedir(slug.toUpperCase() + ".PRESTAPP.TEST").andExpect(status().isOk());

        jdbcTemplate.update("UPDATE prestamistas SET estado = 'SUSPENDIDO' WHERE id = ?", prestamista.id());
        pedir(slug + ".prestapp.test").andExpect(status().isOk());
    }

    @Test
    void rechazaSubdominiosInexistentesAnidadosYOtrosDominiosSinErroresInternos() throws Exception {
        pedir("no-existe-nadie.prestapp.test").andExpect(status().isNotFound());
        pedir("a.inicial.prestapp.test").andExpect(status().isNotFound());
        pedir("inicial.otro-dominio.com").andExpect(status().isNotFound());
        pedir("prestapp.test.evil.com").andExpect(status().isNotFound());
        pedir("").andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/tls/permitido")).andExpect(status().isNotFound());
    }

    private ResultActions pedir(String dominio) throws Exception {
        return mockMvc.perform(get("/api/v1/tls/permitido").param("domain", dominio));
    }
}
