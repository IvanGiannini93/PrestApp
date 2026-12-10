package com.prestapp.domain.service;

import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.Prestamo;
import com.prestapp.domain.model.enums.FrecuenciaPago;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fechas de vencimiento de las cuotas según la frecuencia.
 */
class FechasCuotasTest {

    private final CuotaCalculatorService calculadora = new CuotaCalculatorService();

    @Test
    void mensualUsaMesCalendarioYElUltimoDiaSiElMesEsMasCorto() {
        assertThat(fechas(FrecuenciaPago.MENSUAL, LocalDate.of(2027, 1, 31), 5, 0)).containsExactly(
                LocalDate.of(2027, 1, 31),
                LocalDate.of(2027, 2, 28),
                LocalDate.of(2027, 3, 31),
                LocalDate.of(2027, 4, 30),
                LocalDate.of(2027, 5, 31));
    }

    @Test
    void mensualEnAnioBisiestoVaAl29DeFebrero() {
        assertThat(fechas(FrecuenciaPago.MENSUAL, LocalDate.of(2028, 1, 31), 2, 0))
                .containsExactly(LocalDate.of(2028, 1, 31), LocalDate.of(2028, 2, 29));
    }

    @Test
    void mensualMantieneElDiaDelMesDuranteUnAnio() {
        List<LocalDate> fechas = fechas(FrecuenciaPago.MENSUAL, LocalDate.of(2027, 3, 15), 12, 0);
        assertThat(fechas).allMatch(f -> f.getDayOfMonth() == 15);
        assertThat(fechas.get(11)).isEqualTo(LocalDate.of(2028, 2, 15));
    }

    @Test
    void losDiasDeGraciaSeSumanDespuesDelMesCalendario() {
        assertThat(fechas(FrecuenciaPago.MENSUAL, LocalDate.of(2027, 1, 31), 2, 3))
                .containsExactly(LocalDate.of(2027, 2, 3), LocalDate.of(2027, 3, 3));
    }

    @Test
    void lasOtrasFrecuenciasSiguenSumandoDiasFijos() {
        LocalDate inicio = LocalDate.of(2027, 1, 31);
        assertThat(fechas(FrecuenciaPago.DIARIA, inicio, 3, 0))
                .containsExactly(inicio, inicio.plusDays(1), inicio.plusDays(2));
        assertThat(fechas(FrecuenciaPago.SEMANAL, inicio, 3, 0))
                .containsExactly(inicio, inicio.plusDays(7), inicio.plusDays(14));
        assertThat(fechas(FrecuenciaPago.QUINCENAL, inicio, 3, 0))
                .containsExactly(inicio, inicio.plusDays(14), inicio.plusDays(28));
    }

    private List<LocalDate> fechas(FrecuenciaPago frecuencia, LocalDate inicio, int plazo, int diasGracia) {
        Prestamo prestamo = Prestamo.builder()
                .monto(new BigDecimal("1000"))
                .tasaInteres(new BigDecimal("10"))
                .plazo(plazo)
                .frecuencia(frecuencia)
                .fechaInicio(inicio)
                .diasGracia(diasGracia)
                .build();
        return calculadora.calcularCuotas(prestamo).stream().map(Cuota::getFechaVencimiento).toList();
    }
}
