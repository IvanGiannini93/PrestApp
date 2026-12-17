package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestTokens;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.enums.EstadoCuota;
import com.prestapp.domain.repository.CuotaRepository;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.infrastructure.external.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Restricciones de la base: homónimos permitidos, emails largos y número de cuota único por préstamo.
 */
@IntegrationTest
class RestriccionesBaseTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestTokens tokens;

    @Autowired
    private TestDatos datos;

    @Autowired
    private CuotaRepository cuotaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @MockBean
    private EmailService emailService;

    @Test
    void sePuedenRegistrarDosClientesHomonimosDelMismoComercio() throws Exception {
        registrarCliente(unico() + "@test.com").andExpect(status().isCreated());
        registrarCliente(unico() + "@test.com").andExpect(status().isCreated());
    }

    @Test
    void unEmailDe80CaracteresSirveDeUsuario() throws Exception {
        // La parte local admite hasta 64 caracteres: el resto del largo va en el dominio.
        String dominio = "cuenta-de-prueba.com.ar";
        String local = ("largo-" + unico() + "-").repeat(10).substring(0, 80 - 1 - dominio.length());
        String email = local + "@" + dominio;
        assertThat(email).hasSize(80);

        registrarCliente(email).andExpect(status().isCreated());

        assertThat(usuarioRepository.findByPrestamistaIdAndUsername(TestDatos.PRESTAMISTA_INICIAL, email)).isPresent();
    }

    @Test
    void unPrestamoNoPuedeTenerDosCuotasConElMismoNumero() throws Exception {
        JsonNode prestamo = datos.crearPrestamo(1000, 10, 2);
        Cuota existente = cuotaRepository.findById(prestamo.at("/cuotas/0/id").asLong()).orElseThrow();

        Cuota duplicada = Cuota.builder()
                .prestamo(existente.getPrestamo())
                .numeroCuota(existente.getNumeroCuota())
                .monto(existente.getMonto())
                .fechaVencimiento(existente.getFechaVencimiento())
                .estado(EstadoCuota.PENDIENTE)
                .build();

        assertThatThrownBy(() -> cuotaRepository.save(duplicada))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private org.springframework.test.web.servlet.ResultActions registrarCliente(String email) throws Exception {
        String body = """
                {"nombre":"Juan","apellido":"Pérez","razonSocial":"Almacén Don Juan","documento":"%s","telefono":"1100000000","email":"%s"}
                """.formatted(unico(), email);
        return mockMvc.perform(post("/api/v1/clientes")
                .header("Authorization", tokens.admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private static String unico() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
