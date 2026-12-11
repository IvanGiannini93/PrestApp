package com.prestapp.application.usecase;

import com.prestapp.application.dto.response.CuotaResponse;
import com.prestapp.application.dto.response.PrestamoResponse;
import com.prestapp.application.mapper.CuotaMapper;
import com.prestapp.application.mapper.PrestamoMapper;
import com.prestapp.application.util.ValorEnum;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.Prestamo;
import com.prestapp.domain.model.enums.EstadoPrestamo;
import com.prestapp.domain.repository.PrestamoRepository;
import com.prestapp.web.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/**
 * Consultas del portal del cliente. Todo se filtra por el {@code clienteId} del JWT, que llega del controller.
 */
@Service
@RequiredArgsConstructor
public class PortalClienteUseCase {

    /** Préstamos que el cliente sigue pagando: los en mora también (es cuando más necesita verlos). */
    private static final List<EstadoPrestamo> ESTADOS_VIGENTES = List.of(EstadoPrestamo.ACTIVO, EstadoPrestamo.EN_MORA);

    private final PrestamoRepository prestamoRepository;
    private final PrestamoMapper prestamoMapper;
    private final CuotaMapper cuotaMapper;

    /**
     * @param clienteId cliente logueado
     * @return sus préstamos vigentes (activos o en mora)
     */
    @Transactional(readOnly = true)
    public List<PrestamoResponse> prestamosVigentes(Long clienteId) {
        return prestamoRepository.findByClienteIdAndEstadoIn(clienteId, ESTADOS_VIGENTES).stream()
                .map(p -> prestamoMapper.toResponse(p, false))
                .toList();
    }

    /**
     * @param clienteId cliente logueado
     * @param prestamoId préstamo pedido
     * @return detalle con cuotas
     * @throws ResourceNotFoundException si no existe o es de otro cliente (mismo error: no revela si existe)
     */
    @Transactional(readOnly = true)
    public PrestamoResponse detallePrestamo(Long clienteId, Long prestamoId) {
        Prestamo prestamo = prestamoRepository.findById(prestamoId)
                .filter(p -> p.getCliente().getId().equals(clienteId))
                .orElseThrow(() -> new ResourceNotFoundException("Préstamo", prestamoId));
        return prestamoMapper.toResponse(prestamo, true);
    }

    /**
     * @param clienteId cliente logueado
     * @return cuotas impagas de sus préstamos vigentes, por fecha de vencimiento
     */
    @Transactional(readOnly = true)
    public List<CuotaResponse> cuotasPendientes(Long clienteId) {
        return prestamoRepository.findByClienteIdAndEstadoIn(clienteId, ESTADOS_VIGENTES).stream()
                .flatMap(p -> p.getCuotas().stream())
                .filter(Cuota::estaImpaga)
                .sorted(Comparator.comparing(Cuota::getFechaVencimiento))
                .map(cuotaMapper::toResponse)
                .toList();
    }

    /**
     * @param clienteId cliente logueado
     * @param estado    estado a filtrar
     * @return sus préstamos en ese estado, del más nuevo al más viejo
     */
    @Transactional(readOnly = true)
    public List<PrestamoResponse> historial(Long clienteId, String estado) {
        EstadoPrestamo estadoEnum = ValorEnum.parsear(EstadoPrestamo.class, estado, "estado");
        return prestamoRepository.findByClienteIdAndEstado(clienteId, estadoEnum).stream()
                .map(prestamoMapper::toResponse)
                .sorted(Comparator.comparing(PrestamoResponse::getCreatedAt).reversed())
                .toList();
    }
}
