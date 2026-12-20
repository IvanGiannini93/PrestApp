package com.prestapp.application.usecase;

import com.prestapp.application.dto.request.PrestamoRequest;
import com.prestapp.application.dto.response.PrestamoResponse;
import com.prestapp.application.mapper.PrestamoMapper;
import com.prestapp.application.util.ValorEnum;
import com.prestapp.domain.model.Cliente;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.Prestamo;
import com.prestapp.domain.model.enums.EstadoCuota;
import com.prestapp.domain.model.enums.EstadoPrestamo;
import com.prestapp.domain.model.enums.OrdenPrestamos;
import com.prestapp.domain.model.enums.FrecuenciaPago;
import com.prestapp.domain.repository.ClienteRepository;
import com.prestapp.domain.repository.CuotaRepository;
import com.prestapp.domain.repository.PrestamoRepository;
import com.prestapp.domain.service.CuotaCalculatorService;
import com.prestapp.application.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.text.Normalizer;
import java.util.Locale;

/**
 * Caso de uso para gestión de préstamos.
 * <p>
 * Orquesta la creación de préstamos con cálculo automático de cuotas,
 * consulta de préstamos activos y obtención de detalles.
 * </p>
 *
 * @author PrestApp Team
 * @version 1.0.0
 */
@Service
@RequiredArgsConstructor
public class PrestamoUseCase {

    private final PrestamoRepository prestamoRepository;
    private final ClienteRepository clienteRepository;
    private final CuotaRepository cuotaRepository;
    private final CuotaCalculatorService cuotaCalculatorService;
    private final PrestamoMapper prestamoMapper;

    /**
     * Crea un nuevo préstamo con cálculo automático de cuotas.
     * <p>
     * Valida que el cliente exista, crea el préstamo, calcula las cuotas
     * según los parámetros y persiste todo en una transacción.
     * </p>
     *
     * @param request DTO con parámetros del préstamo
     * @return DTO con el préstamo creado y sus cuotas
     * @throws ResourceNotFoundException si el cliente no existe
     */
    @Transactional
    public PrestamoResponse crear(PrestamoRequest request) {
        Cliente cliente = clienteRepository.findById(request.getClienteId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente", request.getClienteId()));

        FrecuenciaPago frecuencia = ValorEnum.parsear(FrecuenciaPago.class, request.getFrecuencia(), "frecuencia");

        Prestamo prestamo = Prestamo.builder()
                .prestamistaId(cliente.getPrestamistaId())
                .cliente(cliente)
                .monto(request.getMonto())
                .tasaInteres(request.getTasaInteres())
                .plazo(request.getPlazo())
                .frecuencia(frecuencia)
                .fechaInicio(request.getFechaInicio())
                .diasGracia(request.getDiasGracia() != null ? request.getDiasGracia() : 0)
                .estado(EstadoPrestamo.ACTIVO)
                .build();

        // Calcular monto total para el saldo restante
        prestamo.setSaldoRestante(
                cuotaCalculatorService.calcularMontoTotal(request.getMonto(), request.getTasaInteres())
        );

        Prestamo saved = prestamoRepository.save(prestamo);

        // Generar cuotas
        List<Cuota> cuotas = cuotaCalculatorService.calcularCuotas(saved);
        List<Cuota> savedCuotas = cuotaRepository.saveAll(cuotas);
        saved.setCuotas(savedCuotas);

        return prestamoMapper.toResponse(saved, true);
    }

    /**
     * Lista préstamos activos con paginación.
     *
     * @param pageable configuración de paginación
     * @return página de préstamos activos
     */
    @Transactional(readOnly = true)
    public Page<PrestamoResponse> listarActivos(Pageable pageable) {
        return prestamoRepository.findByEstado(EstadoPrestamo.ACTIVO, pageable)
                .map(prestamoMapper::toResponse);
    }

    /**
     * Lista préstamos por estado y, opcionalmente, por un término sobre el cliente: parte del nombre, del apellido,
     * de «nombre apellido», de la razón social o del documento (con o sin puntos). Sin distinguir mayúsculas ni
     * tildes («maria» encuentra a María). La búsqueda se hace en la base (todas las páginas).
     *
     * @param estado   estado a filtrar o "TODOS"
     * @param termino  lo que escribió el usuario (opcional)
     * @param orden    RECIENTES o VENCIMIENTO
     * @param pageable configuración de paginación
     * @return página de préstamos
     */
    @Transactional(readOnly = true)
    public Page<PrestamoResponse> buscar(String estado, String termino, String orden, Pageable pageable) {
        boolean todos = "TODOS".equalsIgnoreCase(estado);
        EstadoPrestamo estadoEnum = todos ? EstadoPrestamo.ACTIVO : ValorEnum.parsear(EstadoPrestamo.class, estado, "estado");
        boolean porVencimiento = ValorEnum.parsear(OrdenPrestamos.class, orden, "orden") == OrdenPrestamos.VENCIMIENTO;
        return prestamoRepository.buscar(todos, estadoEnum,
                        patronLike(sinTildes(termino)), patronLike(soloDigitos(termino)), porVencimiento, pageable)
                .map(prestamoMapper::toResponse);
    }

    /** El término en minúsculas, sin tildes y con un solo espacio entre palabras. */
    private static String sinTildes(String termino) {
        if (termino == null) {
            return "";
        }
        String sinMarcas = Normalizer.normalize(termino, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinMarcas.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
    }

    /** Los dígitos de un término que parece un documento («30.123.456»); vacío si tiene letras o no tiene dígitos. */
    private static String soloDigitos(String termino) {
        if (termino == null || !termino.trim().matches("\\d[\\d.\\s-]*")) {
            return "";
        }
        return termino.replaceAll("\\D", "");
    }

    /**
     * Arma el patrón LIKE "contiene" escapando los comodines que escriba el usuario. Vacío = sin filtro.
     */
    private static String patronLike(String texto) {
        if (texto.isEmpty()) {
            return "";
        }
        String escapado = texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escapado + "%";
    }

    /**
     * Obtiene el detalle de un préstamo con sus cuotas.
     *
     * @param id identificador del préstamo
     * @return DTO con detalle completo del préstamo
     * @throws ResourceNotFoundException si el préstamo no existe
     */
    @Transactional(readOnly = true)
    public PrestamoResponse obtenerDetalle(Long id) {
        Prestamo prestamo = prestamoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Préstamo", id));
        return prestamoMapper.toResponse(prestamo, true);
    }

    /**
     * Cancela un préstamo activo.
     * <p>
     * Marca el préstamo como CANCELADO y todas sus cuotas no pagadas
     * como CANCELADA. Solo se puede cancelar un préstamo que no esté
     * ya completado o cancelado.
     * </p>
     *
     * @param id identificador del préstamo a cancelar
     * @return DTO con el préstamo actualizado
     * @throws ResourceNotFoundException si el préstamo no existe
     * @throws com.prestapp.application.exception.BusinessException si el préstamo no se puede cancelar
     */
    @Transactional
    public PrestamoResponse cancelar(Long id) {
        Prestamo prestamo = prestamoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Préstamo", id));

        if (prestamo.getEstado() == EstadoPrestamo.COMPLETADO) {
            throw new com.prestapp.application.exception.BusinessException("No se puede cancelar un préstamo completado");
        }
        if (prestamo.getEstado() == EstadoPrestamo.CANCELADO) {
            throw new com.prestapp.application.exception.BusinessException("El préstamo ya está cancelado");
        }

        // Cancelar cuotas no pagadas
        List<Cuota> cuotas = cuotaRepository.findByPrestamoId(id);
        for (Cuota cuota : cuotas) {
            if (cuota.getEstado() != EstadoCuota.PAGADA) {
                cuota.setEstado(EstadoCuota.CANCELADA);
                cuotaRepository.save(cuota);
            }
        }

        // Cancelar préstamo
        prestamo.setEstado(EstadoPrestamo.CANCELADO);
        prestamo.setSaldoRestante(java.math.BigDecimal.ZERO);
        prestamoRepository.save(prestamo);

        return prestamoMapper.toResponse(prestamo, true);
    }
}
