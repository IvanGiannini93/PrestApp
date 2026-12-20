package com.prestapp.application.usecase;

import com.prestapp.application.dto.request.ConfiguracionRequest;
import com.prestapp.application.dto.response.ConfiguracionResponse;
import com.prestapp.application.exception.BusinessException;
import com.prestapp.application.security.CurrentUser;
import com.prestapp.application.service.ConfiguracionPrestamistas;
import com.prestapp.domain.model.ConfiguracionPrestamista;
import com.prestapp.domain.repository.ConfiguracionPrestamistaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.ZoneId;

/**
 * Configuración del prestamista del admin: reglas de préstamo, zona horaria, nombre visible, firma de mails y color.
 */
@Service
@RequiredArgsConstructor
public class ConfiguracionUseCase {

    private final ConfiguracionPrestamistaRepository repository;
    private final ConfiguracionPrestamistas configuraciones;
    private final CurrentUser currentUser;

    /**
     * @return configuración del prestamista del usuario
     */
    @Transactional
    public ConfiguracionResponse obtener() {
        return toResponse(configuraciones.crearPorDefecto(currentUser.prestamistaRequerido()));
    }

    /**
     * Reemplaza la configuración del prestamista del usuario. Rige desde el próximo préstamo (los existentes no
     * cambian).
     *
     * @param request configuración nueva
     * @return configuración guardada
     * @throws BusinessException si un mínimo supera a su máximo o la zona horaria no existe
     */
    @Transactional
    public ConfiguracionResponse actualizar(ConfiguracionRequest request) {
        exigirMinimoNoMayor(request.getMontoMinimo(), request.getMontoMaximo(),
                "El monto mínimo no puede ser mayor que el máximo");
        exigirMinimoNoMayor(request.getTasaMinima(), request.getTasaMaxima(),
                "La tasa mínima no puede ser mayor que la máxima");
        exigirMinimoNoMayor(BigDecimal.valueOf(request.getPlazoMinimo()), BigDecimal.valueOf(request.getPlazoMaximo()),
                "El plazo mínimo no puede ser mayor que el máximo");
        ZoneId zona = zona(request.getZonaHoraria());

        long prestamistaId = currentUser.prestamistaRequerido();
        ConfiguracionPrestamista configuracion = configuraciones.crearPorDefecto(prestamistaId);
        configuracion.setMontoMinimo(request.getMontoMinimo());
        configuracion.setMontoMaximo(request.getMontoMaximo());
        configuracion.setTasaMinima(request.getTasaMinima());
        configuracion.setTasaMaxima(request.getTasaMaxima());
        configuracion.setPlazoMinimo(request.getPlazoMinimo());
        configuracion.setPlazoMaximo(request.getPlazoMaximo());
        configuracion.setDiasGraciaMaximo(request.getDiasGraciaMaximo());
        configuracion.setZonaHoraria(zona.getId());
        configuracion.setNombreVisible(request.getNombreVisible().trim());
        configuracion.setFirmaMails(request.getFirmaMails().trim());
        if (request.getColorMarca() != null) {
            configuracion.setColorMarca(request.getColorMarca());
        }
        if (request.getTelefonoContacto() != null) {
            configuracion.setTelefonoContacto(textoOpcional(request.getTelefonoContacto()));
        }
        if (request.getAliasPago() != null) {
            configuracion.setAliasPago(textoOpcional(request.getAliasPago()));
        }
        ConfiguracionPrestamista guardada = repository.save(configuracion);
        configuraciones.olvidar(prestamistaId);
        return toResponse(guardada);
    }

    private static void exigirMinimoNoMayor(BigDecimal minimo, BigDecimal maximo, String mensaje) {
        if (minimo.compareTo(maximo) > 0) {
            throw new BusinessException(mensaje);
        }
    }

    /** Solo regiones IANA (no offsets fijos como +03:00, que no siguen cambios de horario). */
    private static ZoneId zona(String zonaHoraria) {
        String id = zonaHoraria.trim();
        if (!ZoneId.getAvailableZoneIds().contains(id)) {
            throw new BusinessException("La zona horaria '" + zonaHoraria + "' no existe (ej. America/Argentina/Buenos_Aires)");
        }
        return ZoneId.of(id);
    }

    private static ConfiguracionResponse toResponse(ConfiguracionPrestamista c) {
        return ConfiguracionResponse.builder()
                .montoMinimo(c.getMontoMinimo())
                .montoMaximo(c.getMontoMaximo())
                .tasaMinima(c.getTasaMinima())
                .tasaMaxima(c.getTasaMaxima())
                .plazoMinimo(c.getPlazoMinimo())
                .plazoMaximo(c.getPlazoMaximo())
                .diasGraciaMaximo(c.getDiasGraciaMaximo())
                .zonaHoraria(c.getZonaHoraria())
                .nombreVisible(c.getNombreVisible())
                .firmaMails(c.getFirmaMails())
                .colorMarca(c.getColorMarca())
                .telefonoContacto(c.getTelefonoContacto())
                .aliasPago(c.getAliasPago())
                .build();
    }

    private static String textoOpcional(String texto) {
        return texto.isBlank() ? null : texto.trim();
    }
}
