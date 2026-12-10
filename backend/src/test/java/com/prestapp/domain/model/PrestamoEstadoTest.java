package com.prestapp.domain.model;

import com.prestapp.domain.model.enums.EstadoCuota;
import com.prestapp.domain.model.enums.EstadoPrestamo;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regla única de estado y saldo del préstamo ({@link Prestamo#recalcularEstadoYSaldo()})
 * y paso de cuotas a mora ({@link Cuota#marcarEnMoraSiVencio(LocalDate)}).
 */
class PrestamoEstadoTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 10);

    @Test
    void conCuotasPendientesQuedaActivoYElSaldoEsLaSumaDeLasImpagas() {
        Prestamo p = prestamo(EstadoPrestamo.EN_MORA, "999",
                cuota(EstadoCuota.PAGADA, "100"), cuota(EstadoCuota.PENDIENTE, "100"), cuota(EstadoCuota.PENDIENTE, "100.50"));

        p.recalcularEstadoYSaldo();

        assertThat(p.getEstado()).isEqualTo(EstadoPrestamo.ACTIVO);
        assertThat(p.getSaldoRestante()).isEqualByComparingTo("200.50");
    }

    @Test
    void conAlgunaCuotaEnMoraQuedaEnMora() {
        Prestamo p = prestamo(EstadoPrestamo.ACTIVO, "300",
                cuota(EstadoCuota.PAGADA, "100"), cuota(EstadoCuota.EN_MORA, "100"), cuota(EstadoCuota.PENDIENTE, "100"));

        p.recalcularEstadoYSaldo();

        assertThat(p.getEstado()).isEqualTo(EstadoPrestamo.EN_MORA);
        assertThat(p.getSaldoRestante()).isEqualByComparingTo("200");
    }

    @Test
    void conTodasPagadasQuedaCompletadoConSaldoCero() {
        Prestamo p = prestamo(EstadoPrestamo.EN_MORA, "100",
                cuota(EstadoCuota.PAGADA, "100"), cuota(EstadoCuota.PAGADA, "100"));

        p.recalcularEstadoYSaldo();

        assertThat(p.getEstado()).isEqualTo(EstadoPrestamo.COMPLETADO);
        assertThat(p.getSaldoRestante()).isEqualByComparingTo("0");
    }

    @Test
    void unCompletadoConUnaCuotaQueVuelveAPendienteQuedaActivo() {
        Cuota anulada = cuota(EstadoCuota.PAGADA, "100");
        Prestamo p = prestamo(EstadoPrestamo.COMPLETADO, "0", cuota(EstadoCuota.PAGADA, "100"), anulada);

        anulada.setEstado(EstadoCuota.PENDIENTE);
        p.recalcularEstadoYSaldo();

        assertThat(p.getEstado()).isEqualTo(EstadoPrestamo.ACTIVO);
        assertThat(p.getSaldoRestante()).isEqualByComparingTo("100");
    }

    @Test
    void unCanceladoNoCambiaNiEstadoNiSaldo() {
        Prestamo p = prestamo(EstadoPrestamo.CANCELADO, "0",
                cuota(EstadoCuota.PAGADA, "100"), cuota(EstadoCuota.CANCELADA, "100"));

        p.recalcularEstadoYSaldo();

        assertThat(p.getEstado()).isEqualTo(EstadoPrestamo.CANCELADO);
        assertThat(p.getSaldoRestante()).isEqualByComparingTo("0");
    }

    @Test
    void sinCuotasNoCambia() {
        Prestamo p = prestamo(EstadoPrestamo.ACTIVO, "500");

        p.recalcularEstadoYSaldo();

        assertThat(p.getEstado()).isEqualTo(EstadoPrestamo.ACTIVO);
        assertThat(p.getSaldoRestante()).isEqualByComparingTo("500");
    }

    @Test
    void unaCuotaPendientePasaAMoraSoloSiVencioAntesDeHoy() {
        Cuota vencida = cuota(EstadoCuota.PENDIENTE, "100", HOY.minusDays(1));
        Cuota venceHoy = cuota(EstadoCuota.PENDIENTE, "100", HOY);
        Cuota pagadaVencida = cuota(EstadoCuota.PAGADA, "100", HOY.minusDays(5));

        assertThat(vencida.marcarEnMoraSiVencio(HOY)).isTrue();
        assertThat(vencida.getEstado()).isEqualTo(EstadoCuota.EN_MORA);
        assertThat(venceHoy.marcarEnMoraSiVencio(HOY)).isFalse();
        assertThat(venceHoy.getEstado()).isEqualTo(EstadoCuota.PENDIENTE);
        assertThat(pagadaVencida.marcarEnMoraSiVencio(HOY)).isFalse();
        assertThat(pagadaVencida.getEstado()).isEqualTo(EstadoCuota.PAGADA);
    }

    private static Prestamo prestamo(EstadoPrestamo estado, String saldo, Cuota... cuotas) {
        Prestamo p = Prestamo.builder()
                .estado(estado)
                .saldoRestante(new BigDecimal(saldo))
                .cuotas(new ArrayList<>(Arrays.asList(cuotas)))
                .build();
        Arrays.stream(cuotas).forEach(c -> c.setPrestamo(p));
        return p;
    }

    private static Cuota cuota(EstadoCuota estado, String monto) {
        return cuota(estado, monto, HOY.plusDays(7));
    }

    private static Cuota cuota(EstadoCuota estado, String monto, LocalDate vencimiento) {
        return Cuota.builder()
                .estado(estado)
                .monto(new BigDecimal(monto))
                .fechaVencimiento(vencimiento)
                .build();
    }
}
