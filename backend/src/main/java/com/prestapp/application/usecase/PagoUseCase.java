package com.prestapp.application.usecase;

import com.prestapp.application.dto.request.PagoRequest;
import com.prestapp.application.dto.response.PagoResponse;
import com.prestapp.application.mapper.PagoMapper;
import com.prestapp.application.security.CurrentUser;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.Pago;
import com.prestapp.domain.model.Prestamo;
import com.prestapp.domain.model.enums.EstadoCuota;
import com.prestapp.domain.model.enums.EstadoPrestamo;
import com.prestapp.domain.model.enums.MedioPago;
import com.prestapp.domain.repository.CuotaRepository;
import com.prestapp.domain.repository.PagoRepository;
import com.prestapp.domain.repository.PrestamoRepository;
import com.prestapp.application.exception.BusinessException;
import com.prestapp.application.util.ValorEnum;
import com.prestapp.application.exception.ConflictException;
import com.prestapp.application.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static com.prestapp.application.util.Formatos.fecha;
import static com.prestapp.application.util.Formatos.moneda;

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

    /** Hasta cuántos días atrás se puede registrar un cobro (la fecha real, si se carga tarde). */
    public static final int DIAS_HACIA_ATRAS = 30;


    private final CuotaRepository cuotaRepository;
    private final PrestamoRepository prestamoRepository;
    private final PagoRepository pagoRepository;
    private final PagoMapper pagoMapper;
    private final CurrentUser currentUser;
    private final Clock clock;

    /**
     * Registra un pago de una cuota, a nombre del usuario logueado. Por defecto es lo que falta de la cuota, con
     * fecha de hoy; puede ser parcial (la cuota sigue impaga con su saldo) y con la fecha real del cobro, hasta
     * {@link #DIAS_HACIA_ATRAS} días atrás y nunca antes del alta del préstamo. La cuota queda PAGADA cuando se
     * completa, con la fecha real del pago que la completó.
     *
     * @param cuotaId ID de la cuota
     * @param request medio de pago (EFECTIVO, TRANSFERENCIA u OTRO), monto y fecha opcionales
     * @return pago registrado
     * @throws ResourceNotFoundException si la cuota no existe
     * @throws ConflictException si la cuota ya está pagada
     * @throws BusinessException si la cuota está cancelada, el medio no es válido, el monto supera lo que falta o la
     *                           fecha está fuera de rango
     */
    @Transactional
    public PagoResponse registrarPago(Long cuotaId, PagoRequest request) {
        String usuario = currentUser.username();
        MedioPago medio = parsearMedioPago(request.getMedioPago());
        Cuota cuota = bloquearCuotaYPrestamo(cuotaId);

        if (cuota.getEstado() == EstadoCuota.PAGADA) {
            throw new ConflictException("La cuota #" + cuota.getNumeroCuota() + " ya fue pagada");
        }
        if (cuota.getEstado() == EstadoCuota.CANCELADA) {
            throw new BusinessException("La cuota #" + cuota.getNumeroCuota() + " está cancelada y no se puede pagar");
        }

        Prestamo prestamo = cuota.getPrestamo();
        BigDecimal monto = request.getMonto() != null ? request.getMonto() : cuota.saldo();
        if (monto.compareTo(cuota.saldo()) > 0) {
            throw new BusinessException("El monto supera lo que falta de la cuota #" + cuota.getNumeroCuota()
                    + " (" + moneda(cuota.saldo()) + "). Para adelantar, cobrá la cuota siguiente aparte.");
        }
        LocalDate fecha = fechaDelCobro(request.getFecha(), prestamo);

        cuota.sumarPago(monto, fecha);
        prestamo.recalcularEstadoYSaldo();

        Pago pago = pagoRepository.save(Pago.builder()
                .prestamistaId(cuota.getPrestamistaId())
                .cuota(cuota)
                .monto(monto)
                .fechaPago(fecha)
                .medioPago(medio)
                .registradoPor(usuario)
                .build());
        log.info("Pago {} registrado: {} de la cuota {} del préstamo {} con fecha {}, {} por {}",
                pago.getId(), monto, cuota.getId(), prestamo.getId(), fecha, medio, usuario);
        return pagoMapper.toResponse(pago);
    }

    /**
     * Anula un pago: su monto vuelve a lo que falta de la cuota; si estaba PAGADA, vuelve a PENDIENTE (o EN_MORA si
     * ya venció), y se recalcula el estado del préstamo. Queda registrada a nombre del usuario logueado.
     *
     * @param pagoId  ID del pago
     * @param motivo  motivo de la anulación
     * @return pago anulado
     * @throws ResourceNotFoundException si el pago no existe
     * @throws ConflictException si el pago ya estaba anulado
     * @throws BusinessException si el préstamo está cancelado
     */
    @Transactional
    public PagoResponse anularPago(Long pagoId, String motivo) {
        String usuario = currentUser.username();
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
        cuota.restarPago(pago.getMonto(), LocalDate.now(clock));
        prestamo.recalcularEstadoYSaldo();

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

    /**
     * Fecha real del cobro: la pedida o, sin ella, hoy. No puede ser futura, ni de más de {@link #DIAS_HACIA_ATRAS}
     * días atrás, ni anterior al alta del préstamo.
     */
    private LocalDate fechaDelCobro(LocalDate pedida, Prestamo prestamo) {
        LocalDate hoy = LocalDate.now(clock);
        if (pedida == null) {
            return hoy;
        }
        if (pedida.isAfter(hoy)) {
            throw new BusinessException("La fecha del cobro no puede ser futura");
        }
        if (pedida.isBefore(hoy.minusDays(DIAS_HACIA_ATRAS))) {
            throw new BusinessException("La fecha del cobro puede ser de hasta " + DIAS_HACIA_ATRAS + " días atrás");
        }
        // createdAt se guarda en la hora de la JVM (@PrePersist), que PrestAppApplication fija al arrancar; el día de
        // alta se cuenta en la zona del prestamista.
        LocalDate alta = prestamo.getCreatedAt().atZone(ZoneId.systemDefault()).withZoneSameInstant(clock.getZone())
                .toLocalDate();
        if (pedida.isBefore(alta)) {
            throw new BusinessException("La fecha del cobro no puede ser anterior al alta del préstamo ("
                    + fecha(alta) + ")");
        }
        return pedida;
    }

    /** NO_REGISTRADO solo existe para los pagos anteriores al registro del medio: no se acepta en uno nuevo. */
    private static MedioPago parsearMedioPago(String valor) {
        return ValorEnum.buscar(MedioPago.class, valor)
                .filter(medio -> medio != MedioPago.NO_REGISTRADO)
                .orElseThrow(() -> new BusinessException("Medio de pago inválido: usá EFECTIVO, TRANSFERENCIA u OTRO"));
    }
}
