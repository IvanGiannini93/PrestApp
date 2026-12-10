package com.prestapp.application.usecase;

import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.Prestamo;
import com.prestapp.domain.model.enums.EstadoCuota;
import com.prestapp.domain.model.enums.EstadoPrestamo;
import com.prestapp.domain.repository.CuotaRepository;
import com.prestapp.domain.repository.PrestamoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Detección de mora y recálculo de estado y saldo de los préstamos vigentes.
 * <p>
 * Lo usan el arranque de la aplicación y el job diario de las 00:01.
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MoraUseCase {

    private final CuotaRepository cuotaRepository;
    private final PrestamoRepository prestamoRepository;

    /**
     * Marca como EN_MORA las cuotas pendientes vencidas antes de {@code hoy} y recalcula estado y saldo
     * de todos los préstamos ACTIVO y EN_MORA (corrige también inconsistencias previas).
     *
     * @param hoy fecha de referencia (zona America/Argentina/Buenos_Aires)
     * @return cantidad de préstamos cuyo estado o saldo cambió
     */
    @Transactional
    public int actualizarMora(LocalDate hoy) {
        List<Cuota> vencidas = cuotaRepository.findByFechaVencimientoBeforeAndEstado(hoy, EstadoCuota.PENDIENTE);
        long marcadas = vencidas.stream().filter(c -> c.marcarEnMoraSiVencio(hoy)).count();
        if (marcadas > 0) {
            log.info("Se marcaron {} cuotas como EN_MORA", marcadas);
        }

        List<Prestamo> prestamos = new ArrayList<>(prestamoRepository.findAllByEstado(EstadoPrestamo.ACTIVO));
        prestamos.addAll(prestamoRepository.findAllByEstado(EstadoPrestamo.EN_MORA));

        int cambiados = 0;
        for (Prestamo prestamo : prestamos) {
            EstadoPrestamo estadoAntes = prestamo.getEstado();
            BigDecimal saldoAntes = prestamo.getSaldoRestante();
            prestamo.recalcularEstadoYSaldo();
            boolean cambioEstado = estadoAntes != prestamo.getEstado();
            boolean cambioSaldo = !Objects.equals(
                    saldoAntes == null ? null : saldoAntes.stripTrailingZeros(),
                    prestamo.getSaldoRestante().stripTrailingZeros());
            if (cambioEstado || cambioSaldo) {
                log.info("Préstamo #{}: estado {} -> {}, saldo {} -> {}", prestamo.getId(),
                        estadoAntes, prestamo.getEstado(), saldoAntes, prestamo.getSaldoRestante());
                cambiados++;
            }
        }
        log.info("Mora actualizada: {} préstamos revisados, {} con cambios", prestamos.size(), cambiados);
        return cambiados;
    }
}
