package com.prestapp.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.prestapp.IntegrationTest;
import com.prestapp.TestDatos;
import com.prestapp.TestDatos.OtroPrestamista;
import com.prestapp.application.port.Mail;
import com.prestapp.application.service.MailsDelPrestamista;
import com.prestapp.infrastructure.external.EmailService;
import com.prestapp.infrastructure.external.JobsPorPrestamista;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Los mails de cada prestamista salen con su nombre (remitente y asunto), su firma y enlaces a su subdominio.
 */
@IntegrationTest
class MailsPorPrestamistaTest {

    @MockBean
    private EmailService emailService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestDatos datos;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JobsPorPrestamista jobs;

    @Autowired
    private MailsDelPrestamista mails;

    private Caso a;
    private Caso b;

    /** Un prestamista con su nombre y firma, y el cliente de un préstamo suyo. */
    private record Caso(OtroPrestamista prestamista, String slug, String nombre, String firma, String emailCliente,
                        long cuotaId) {

        String portal() {
            return "https://" + slug + ".prestapp.test";
        }
    }

    @BeforeEach
    void dosPrestamistas() throws Exception {
        when(emailService.sendEmail(any(Mail.class))).thenReturn(true);
        a = cargar("Préstamos García", "Juan García - 11 5555-0001");
        b = cargar("Créditos del Sur", "Equipo Créditos del Sur");
    }

    @Test
    void elMailDeAccesoSaleConElNombreLaFirmaYElEnlaceDeCadaPrestamista() {
        verificar(enviadoDespuesDelCommit(a.emailCliente()), a, "Tu acceso", a.portal() + "/invitacion/");
        verificar(enviadoDespuesDelCommit(b.emailCliente()), b, "Tu acceso", b.portal() + "/invitacion/");
    }

    @Test
    void elMailDeRecuperacionSaleConLosDatosDelPrestamistaDelUsuario() throws Exception {
        for (Caso caso : List.of(a, b)) {
            mockMvc.perform(post("/api/v1/auth/recuperar-password")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"%s\",\"prestamista\":\"%s\"}"
                                    .formatted(caso.emailCliente(), caso.slug())))
                    .andExpect(status().isOk());
        }

        verificar(enviadoDespuesDelCommit(a.emailCliente()), a, "Recuperación de contraseña",
                a.portal() + "/recuperar-password");
        verificar(enviadoDespuesDelCommit(b.emailCliente()), b, "Recuperación de contraseña",
                b.portal() + "/recuperar-password");
    }

    @Test
    void elRecordatorioSaleConLosDatosDeSuPrestamista() {
        LocalDate maniana = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")).plusDays(1);
        jdbcTemplate.update("UPDATE cuotas SET fecha_vencimiento = ? WHERE id IN (?, ?)", maniana, a.cuotaId(),
                b.cuotaId());

        jobs.enviarRecordatorios(todos -> true);

        ArgumentCaptor<Mail> mail = ArgumentCaptor.forClass(Mail.class);
        verify(emailService, atLeastOnce()).sendEmail(mail.capture());
        verificar(ultimoA(mail.getAllValues(), a.emailCliente()), a, "Recordatorio de pago", a.portal() + "/login");
        verificar(ultimoA(mail.getAllValues(), b.emailCliente()), b, "Recordatorio de pago", b.portal() + "/login");
    }

    @Test
    void laBienvenidaAlAdminLlevaSuContrasenaTemporalYElEnlaceDeSuPrestamista() {
        Mail mail = mails.bienvenidaAdmin(a.prestamista().id(), "duenio@garcia.test", "Juan", "garcia-admin",
                "Temp-1234");

        verificar(mail, a, "Tu cuenta", a.portal() + "/login");
        assertThat(mail.destino()).isEqualTo("duenio@garcia.test");
        assertThat(mail.cuerpo()).startsWith("Hola Juan,");
        assertThat(mail.cuerpo()).contains("Usuario: garcia-admin", "Contraseña temporal: Temp-1234",
                "te vamos a pedir que la cambies");
    }

    private static void verificar(Mail mail, Caso caso, String asunto, String enlace) {
        assertThat(mail.remitente()).isEqualTo(caso.nombre());
        assertThat(mail.asunto()).isEqualTo(caso.nombre() + " - " + asunto);
        assertThat(mail.cuerpo()).contains(enlace).endsWith("\n" + caso.firma());
        assertThat(mail.html()).as("versión con formato: botón con el enlace y el nombre del prestamista")
                .contains("href=\"" + enlace).contains(caso.nombre());
    }

    private Mail enviadoDespuesDelCommit(String destino) {
        ArgumentCaptor<Mail> mail = ArgumentCaptor.forClass(Mail.class);
        verify(emailService, atLeastOnce()).enviarDespuesDelCommit(mail.capture());
        return ultimoA(mail.getAllValues(), destino);
    }

    private static Mail ultimoA(List<Mail> enviados, String destino) {
        return enviados.stream().filter(mail -> destino.equals(mail.destino()))
                .reduce((anterior, ultimo) -> ultimo).orElseThrow();
    }

    private Caso cargar(String nombre, String firma) throws Exception {
        OtroPrestamista prestamista = datos.nuevoPrestamista();
        mockMvc.perform(put("/api/v1/configuracion").header("Authorization", prestamista.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"montoMinimo":1,"montoMaximo":1000000,"tasaMinima":0.1,"tasaMaxima":100,"plazoMinimo":1,
                                 "plazoMaximo":365,"diasGraciaMaximo":30,"zonaHoraria":"America/Argentina/Buenos_Aires",
                                 "nombreVisible":"%s","firmaMails":"%s"}
                                """.formatted(nombre, firma)))
                .andExpect(status().isOk());
        JsonNode prestamo = datos.crearPrestamo(prestamista.token(), 1000, 10, 3);
        String email = jdbcTemplate.queryForObject("SELECT email FROM clientes WHERE id = ?", String.class,
                prestamo.get("clienteId").asLong());
        String slug = jdbcTemplate.queryForObject("SELECT slug FROM prestamistas WHERE id = ?", String.class,
                prestamista.id());
        return new Caso(prestamista, slug, nombre, firma, email, prestamo.at("/cuotas/0/id").asLong());
    }
}
