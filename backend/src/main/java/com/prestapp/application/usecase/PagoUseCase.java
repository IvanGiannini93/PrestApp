package com.prestapp.application.usecase;

import com.prestapp.application.dto.response.PagoResponse;
import com.prestapp.application.mapper.PagoMapper;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.Pago;
import com.prestapp.domain.model.Prestamo;
import com.prestapp.domain.model.enums.EstadoCuota;
import com.prestapp.domain.model.enums.EstadoPrestamo;
import com.prestapp.domain.model.enums.MedioPago;
import com.prestapp.domain.repository.CuotaRepository;
import com.prestapp.domain.repository.PagoRepository;
import com.prestapp.domain.repository.PrestamoRepository;
import com.prestapp.domain.service.MoraDetectorService;
import com.prestapp.web.exception.BusinessException;
import com.prestapp.web.exception.ConflictException;
import com.prestapp.web.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

/**
 * Registro y anulación de pagos de cuotas.
 * <p>
 * Pagar marca la cuota como PAGADA, descuenta su monto del saldo del préstamo y deja un {@link Pago}
 * con el medio y el usuario que lo registró. Anular revierte todo eso y guarda motivo, usuario y momento.
 * </p>
 * <p>
 * Concurrencia: ambas operaciones bloquean primero el préstamo y después la cuota, siempre en ese orden,
 * así dos operaciones sobre el mismo préstamo se ejecutan de a una y no hay deadlocks.
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PagoUseCase {

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    private final CuotaRepository cuotaRepository;
    private final PrestamoRepository prestamoRepository;
    private final PagoRepository pagoRepository;
    private final MoraDetectorService moraDetectorService;
    private final PagoMapper pagoMapper;

    /**
     * Registra el pago de una cuota por su monto completo.
     *
     * @param cuotaId   ID de la cuota
     * @param medioPago medio de pago (EFECTIVO, TRANSFERENCIA u OTRO)
     * @param usuario   usuario que registra el pago
     * @return pago registrado
     * @throws ResourceNotFoundException si la cuota no existe
     * @throws ConflictException si la cuota ya está pagada
     * @throws BusinessException si la cuota está cancelada o el medio de pago no es válido
     */
    @Transactional
    public PagoResponse registrarPago(Long cuotaId, String medioPago, String usuario) {
        MedioPago medio = parsearMedioPago(medioPago);
        Cuota cuota = bloquearCuotaYPrestamo(cuotaId);

        if (cuota.getEstado() == EstadoCuota.PAGADA) {
            throw new ConflictException("La cuota #" + cuota.getNumeroCuota() + " ya fue pagada");
        }
        if (cuota.getEstado() == EstadoCuota.CANCELADA) {
            throw new BusinessException("La cuota #" + cuota.getNumeroCuota() + " está cancelada y no se puede pagar");
        }

        LocalDate hoy = LocalDate.now(ZONA);
        cuota.setEstado(EstadoCuota.PAGADA);
        cuota.setFechaPago(hoy);

        Prestamo prestamo = cuota.getPrestamo();
        prestamo.setSaldoRestante(prestamo.getSaldoRestante().subtract(cuota.getMonto()));
        moraDetectorService.actualizarEstadoPrestamo(prestamo);

        Pago pago = pagoRepository.save(Pago.builder()
                .cuota(cuota)
                .monto(cuota.getMonto())
                .fechaPago(hoy)
                .medioPago(medio)
                .registradoPor(usuario)
                .build());
        log.info("Pago {} registrado: cuota {} del préstamo {}, {} por {}",
                pago.getId(), cuota.getId(), prestamo.getId(), medio, usuario);
        return pagoMapper.toResponse(pago);
    }

    /**
     * Anula un pago: la cuota vuelve a PENDIENTE (o EN_MORA si ya venció), el monto vuelve al saldo
     * y se recalcula el estado del préstamo.
     *
     * @param pagoId  ID del pago
     * @param motivo  motivo de la anulación
     * @param usuario usuario que anula
     * @return pago anulado
     * @throws ResourceNotFoundException si el pago no existe
     * @throws ConflictException si el pago ya estaba anulado
     * @throws BusinessException si el préstamo está cancelado
     */
    @Transactional
    public PagoResponse anularPago(Long pagoId, String motivo, String usuario) {
        Long cuotaId = pagoRepository.findCuotaIdByPagoId(pagoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pago", pagoId));
        Cuota cuota = bloquearCuotaYPrestamo(cuotaId);
        Pago pago = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pago", pagoId));

        if (Boolean.TRUE.equals(pago.getAnulado())) {
            throw new ConflictException("El pago ya fue anulado");
        }
        Prestamo prestamo = cuota.getPrestamo();
        if (prestamo.getEstado() == EstadoPrestamo.CANCELADO) {
            throw new BusinessException("El préstamo está cancelado: no se pueden anular sus pagos");
        }

        pago.anular(motivo.trim(), usuario);
        cuota.setEstado(EstadoCuota.PENDIENTE);
        cuota.setFechaPago(null);
        moraDetectorService.detectarMora(List.of(cuota), LocalDate.now(ZONA));

        prestamo.setSaldoRestante(prestamo.getSaldoRestante().add(pago.getMonto()));
        moraDetectorService.actualizarEstadoPrestamo(prestamo);

        log.info("Pago {} anulado por {}: cuota {} del préstamo {} vuelve a {}",
                pagoId, usuario, cuota.getId(), prestamo.getId(), cuota.getEstado());
        return pagoMapper.toResponse(pagoRepository.save(pago));
    }

    /**
     * Lista los pagos (vigentes y anulados) de un préstamo, del más reciente al más antiguo.
     *
     * @param prestamoId ID del préstamo
     * @return pagos del préstamo
     * @throws ResourceNotFoundException si el préstamo no existe
     */
    @Transactional(readOnly = true)
    public List<PagoResponse> listarPorPrestamo(Long prestamoId) {
        if (prestamoRepository.findById(prestamoId).isEmpty()) {
            throw new ResourceNotFoundException("Prestamo", prestamoId);
        }
        return pagoRepository.findByPrestamoId(prestamoId).stream()
                .map(pagoMapper::toResponse)
                .toList();
    }

    /**
     * Bloquea el préstamo y después la cuota (SELECT ... FOR UPDATE), en ese orden.
     */
    private Cuota bloquearCuotaYPrestamo(Long cuotaId) {
        Long prestamoId = cuotaRepository.findPrestamoIdByCuotaId(cuotaId)
                .orElseThrow(() -> new ResourceNotFoundException("Cuota", cuotaId));
        prestamoRepository.findByIdParaActualizar(prestamoId)
                .orElseThrow(() -> new ResourceNotFoundException("Prestamo", prestamoId));
        return cuotaRepository.findByIdParaActualizar(cuotaId)
                .orElseThrow(() -> new ResourceNotFoundException("Cuota", cuotaId));
    }

    private MedioPago parsearMedioPago(String valor) {
        try {
            MedioPago medio = MedioPago.valueOf(valor.trim().toUpperCase(Locale.ROOT));
            if (medio != MedioPago.NO_REGISTRADO) {
                return medio;
            }
        } catch (IllegalArgumentException e) {
            // cae al error de abajo
        }
        throw new BusinessException("Medio de pago inválido: usá EFECTIVO, TRANSFERENCIA u OTRO");
    }
}
