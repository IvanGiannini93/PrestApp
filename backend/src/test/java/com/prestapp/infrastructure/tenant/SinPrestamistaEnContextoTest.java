package com.prestapp.infrastructure.tenant;

import com.prestapp.IntegrationTest;
import com.prestapp.SinContextoPorDefecto;
import com.prestapp.domain.repository.ClienteRepository;
import com.prestapp.infrastructure.external.EmailService;
import com.prestapp.infrastructure.external.NotificationScheduler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Como en producción: fuera de un request autenticado nadie abre un contexto. Sin prestamista, el acceso a datos
 * falla; lo que cruza prestamistas a propósito ({@code @OperacionDePlataforma}) funciona.
 */
@IntegrationTest
@SinContextoPorDefecto
class SinPrestamistaEnContextoTest {

    @MockBean
    private EmailService emailService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private NotificationScheduler notificationScheduler;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void leerSinPrestamistaFallaEnVezDeDevolverTodo() {
        assertThatThrownBy(() -> clienteRepository.findAll())
                .hasStackTraceContaining("sin prestamista en el contexto");
    }

    @Test
    void elLoginYLaRecuperacionDeContrasenaFuncionanSinContexto() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"test-admin-pass\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/recuperar-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nadie@test.com\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void elSqlPropioSinPrestamistaNoVeFilas() {
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM usuarios", Long.class)).isZero();
    }

    @Test
    void losJobsProgramadosCorrenSinContexto() {
        assertThatCode(() -> {
            notificationScheduler.detectarMora();
            notificationScheduler.enviarRecordatorios();
        }).doesNotThrowAnyException();
    }
}
