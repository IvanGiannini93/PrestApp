package com.prestapp.application.service;

import com.prestapp.domain.model.Cliente;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.Prestamo;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Texto del mail de recordatorio.
 */
class RecordatorioMailTest {

    @Test
    void armaElCuerpoConLosDatosDeLaCuotaSinMencionarRecargosYConLaFirmaConfigurada() {
        Cliente cliente = Cliente.builder().nombre("Ana").apellido("Pérez").build();
        Prestamo prestamo = Prestamo.builder()
                .cliente(cliente)
                .plazo(12)
                .saldoRestante(new BigDecimal("12345.5"))
                .build();
        Cuota cuota = Cuota.builder()
                .prestamo(prestamo)
                .numeroCuota(3)
                .monto(new BigDecimal("1028.75"))
                .fechaVencimiento(LocalDate.of(2027, 3, 5))
                .build();

        RecordatorioMail mail = new RecordatorioMail("Préstamos Gómez");

        assertThat(mail.asunto()).isEqualTo("Préstamos Gómez - Recordatorio de pago");
        assertThat(mail.cuerpo(cuota)).isEqualTo("""
                Hola Ana,

                Te recordamos que el 05/03/2027 vence la cuota 3 de 12 de tu préstamo.

                - Monto de la cuota: $ 1.028,75
                - Saldo pendiente del préstamo: $ 12.345,50

                Si ya la pagaste, no tenés que hacer nada.

                Saludos,
                Préstamos Gómez""");
        assertThat(mail.cuerpo(cuota)).doesNotContainIgnoringCase("recargo");
    }
}
