package com.prestapp.application.usecase;

import com.prestapp.application.dto.request.EditarPrestamistaRequest;
import com.prestapp.application.dto.response.PrestamistaPlataformaResponse;
import com.prestapp.application.exception.ResourceNotFoundException;
import com.prestapp.application.tenant.OperacionDePlataforma;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.model.enums.EstadoPrestamista;
import com.prestapp.domain.repository.MetricasPlataformaRepository;
import com.prestapp.domain.repository.PrestamistaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Panel de la plataforma (SUPERADMIN): lista los prestamistas con sus métricas, los edita, los suspende y los
 * reactiva. Nunca expone datos de los clientes.
 * <p>
 * Suspender corta el acceso de todos los usuarios del prestamista: el login responde 403 y los tokens abiertos dejan
 * de valer en el siguiente pedido (el filtro JWT revisa el estado del prestamista). Al reactivar vuelven a entrar.
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlataformaUseCase {

    private final PrestamistaRepository prestamistaRepository;
    private final MetricasPlataformaRepository metricas;

    /**
     * @return todos los prestamistas con sus métricas
     */
    @OperacionDePlataforma
    @Transactional(readOnly = true)
    public List<PrestamistaPlataformaResponse> listar() {
        return metricas.listar().stream().map(PrestamistaPlataformaResponse::de).toList();
    }

    /**
     * Cambia el nombre del prestamista (el slug no se edita).
     *
     * @param prestamistaId prestamista
     * @param request       nombre nuevo
     * @return el prestamista actualizado
     */
    @OperacionDePlataforma
    @Transactional
    public PrestamistaPlataformaResponse editar(long prestamistaId, EditarPrestamistaRequest request) {
        Prestamista prestamista = buscar(prestamistaId);
        prestamista.setNombre(request.getNombre().trim());
        prestamistaRepository.saveAndFlush(prestamista);
        return PrestamistaPlataformaResponse.de(metricas.de(prestamistaId));
    }

    /**
     * Suspende al prestamista: ninguno de sus usuarios entra ni sigue operando, y los jobs lo saltean.
     *
     * @param prestamistaId prestamista
     * @return el prestamista actualizado
     */
    @OperacionDePlataforma
    @Transactional
    public PrestamistaPlataformaResponse suspender(long prestamistaId) {
        return cambiarEstado(prestamistaId, EstadoPrestamista.SUSPENDIDO);
    }

    /**
     * Reactiva al prestamista: sus usuarios vuelven a entrar.
     *
     * @param prestamistaId prestamista
     * @return el prestamista actualizado
     */
    @OperacionDePlataforma
    @Transactional
    public PrestamistaPlataformaResponse reactivar(long prestamistaId) {
        return cambiarEstado(prestamistaId, EstadoPrestamista.ACTIVO);
    }

    private PrestamistaPlataformaResponse cambiarEstado(long prestamistaId, EstadoPrestamista estado) {
        Prestamista prestamista = buscar(prestamistaId);
        prestamista.setEstado(estado);
        prestamistaRepository.saveAndFlush(prestamista);
        log.info("Prestamista {} pasa a {}", prestamista.getSlug(), estado);
        return PrestamistaPlataformaResponse.de(metricas.de(prestamistaId));
    }

    private Prestamista buscar(long prestamistaId) {
        return prestamistaRepository.findById(prestamistaId)
                .orElseThrow(() -> new ResourceNotFoundException("Prestamista", prestamistaId));
    }
}
