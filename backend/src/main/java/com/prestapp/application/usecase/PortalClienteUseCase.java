package com.prestapp.application.usecase;

import com.prestapp.application.dto.response.ContactoPrestamistaResponse;
import com.prestapp.application.dto.response.CuotaResponse;
import com.prestapp.application.dto.response.PagoClienteResponse;
import com.prestapp.application.dto.response.PrestamoResponse;
import com.prestapp.application.mapper.CuotaMapper;
import com.prestapp.application.mapper.PagoMapper;
import com.prestapp.application.service.ConfiguracionPrestamistas;
import com.prestapp.domain.model.ConfiguracionPrestamista;
import com.prestapp.domain.repository.PagoRepository;
import com.prestapp.application.mapper.PrestamoMapper;
import com.prestapp.application.security.CurrentUser;
import com.prestapp.application.util.ValorEnum;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.Prestamo;
import com.prestapp.domain.model.enums.EstadoPrestamo;
import com.prestapp.domain.repository.PrestamoRepository;
import com.prestapp.application.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/**
 * Consultas del portal del cliente. Todo se filtra por el cliente del usuario logueado ({@link CurrentUser}):
 * es el único lugar donde se aplica ese alcance, y el {@code clienteId} nunca llega por parámetro.
 */
@Service
@RequiredArgsConstructor
public class PortalClienteUseCase {

    /** Préstamos que el cliente sigue pagando: los en mora también (es cuando más necesita verlos). */
    private static final List<EstadoPrestamo> ESTADOS_VIGENTES = List.of(EstadoPrestamo.ACTIVO, EstadoPrestamo.EN_MORA);

    private final PrestamoRepository prestamoRepository;
    private final PrestamoMapper prestamoMapper;
    private final CuotaMapper cuotaMapper;
    private final PagoRepository pagoRepository;
    private final PagoMapper pagoMapper;
    private final ConfiguracionPrestamistas configuraciones;
    private final CurrentUser currentUser;

    /**
     * @return préstamos vigentes (activos o en mora) del cliente logueado
     */
    @Transactional(readOnly = true)
    public List<PrestamoResponse> prestamosVigentes() {
        return prestamoRepository.findByClienteIdAndEstadoIn(currentUser.clienteId(), ESTADOS_VIGENTES).stream()
                .map(p -> prestamoMapper.toResponse(p, false))
                .toList();
    }

    /**
     * @param prestamoId préstamo pedido
     * @return detalle con cuotas
     * @throws ResourceNotFoundException si no existe o es de otro cliente (mismo error: no revela si existe)
     */
    @Transactional(readOnly = true)
    public PrestamoResponse detallePrestamo(Long prestamoId) {
        Long clienteId = currentUser.clienteId();
        Prestamo prestamo = prestamoRepository.findById(prestamoId)
                .filter(p -> p.getCliente().getId().equals(clienteId))
                .orElseThrow(() -> new ResourceNotFoundException("Préstamo", prestamoId));
        return prestamoMapper.toResponse(prestamo, true);
    }

    /**
     * @return cuotas impagas de los préstamos vigentes del cliente logueado, por fecha de vencimiento
     */
    @Transactional(readOnly = true)
    public List<CuotaResponse> cuotasPendientes() {
        return prestamoRepository.findByClienteIdAndEstadoIn(currentUser.clienteId(), ESTADOS_VIGENTES).stream()
                .flatMap(p -> p.getCuotas().stream())
                .filter(Cuota::estaImpaga)
                .sorted(Comparator.comparing(Cuota::getFechaVencimiento))
                .map(cuotaMapper::toResponse)
                .toList();
    }

    /**
     * @param estado estado a filtrar
     * @return préstamos del cliente logueado en ese estado, del más nuevo al más viejo
     */
    @Transactional(readOnly = true)
    public List<PrestamoResponse> historial(String estado) {
        EstadoPrestamo estadoEnum = ValorEnum.parsear(EstadoPrestamo.class, estado, "estado");
        return prestamoRepository.findByClienteIdAndEstado(currentUser.clienteId(), estadoEnum).stream()
                .map(prestamoMapper::toResponse)
                .sorted(Comparator.comparing(PrestamoResponse::getCreatedAt).reversed())
                .toList();
    }

    /**
     * Todos los pagos del cliente logueado, también los anulados (con su motivo), para que vea qué se le registró.
     *
     * @return sus pagos, del cobro más reciente al más viejo
     */
    @Transactional(readOnly = true)
    public List<PagoClienteResponse> pagos() {
        return pagoRepository.findByClienteId(currentUser.clienteId()).stream()
                .map(pagoMapper::toClienteResponse)
                .toList();
    }

    /**
     * Cómo contactar a su prestamista y cómo pagarle.
     *
     * @return nombre, teléfono y alias de pago del prestamista del cliente logueado
     */
    @Transactional
    public ContactoPrestamistaResponse contacto() {
        ConfiguracionPrestamista c = configuraciones.crearPorDefecto(currentUser.prestamistaRequerido());
        return new ContactoPrestamistaResponse(c.getNombreVisible(), c.getTelefonoContacto(), c.getAliasPago());
    }
}
