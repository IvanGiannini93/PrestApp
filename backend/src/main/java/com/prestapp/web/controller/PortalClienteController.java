package com.prestapp.web.controller;

import com.prestapp.application.dto.response.ApiResponse;
import com.prestapp.application.dto.response.CuotaResponse;
import com.prestapp.application.dto.response.PrestamoResponse;
import com.prestapp.application.usecase.PortalClienteUseCase;
import com.prestapp.infrastructure.security.JwtAuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST del portal del cliente. Todos los datos se filtran por el clienteId del token JWT.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PortalClienteController {

    private final PortalClienteUseCase portalClienteUseCase;

    /**
     * @param user usuario autenticado (extraído del JWT)
     * @return préstamos vigentes (activos o en mora) del cliente
     */
    @GetMapping("/mi-prestamo")
    public ResponseEntity<ApiResponse<List<PrestamoResponse>>> misPrestamosActivos(
            @AuthenticationPrincipal JwtAuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.success(
                portalClienteUseCase.prestamosVigentes(user.getClienteId()), "Préstamos vigentes obtenidos"));
    }

    /**
     * @param id   ID del préstamo
     * @param user usuario autenticado
     * @return detalle del préstamo con cuotas (404 si no existe o es de otro cliente)
     */
    @GetMapping("/mi-prestamo/{id}")
    public ResponseEntity<ApiResponse<PrestamoResponse>> miPrestamoDetalle(
            @PathVariable Long id,
            @AuthenticationPrincipal JwtAuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.success(
                portalClienteUseCase.detallePrestamo(user.getClienteId(), id), "Detalle del préstamo obtenido"));
    }

    /**
     * @param user usuario autenticado
     * @return cuotas impagas, ordenadas por fecha de vencimiento
     */
    @GetMapping("/mis-cuotas")
    public ResponseEntity<ApiResponse<List<CuotaResponse>>> misCuotasPendientes(
            @AuthenticationPrincipal JwtAuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.success(
                portalClienteUseCase.cuotasPendientes(user.getClienteId()), "Cuotas pendientes obtenidas"));
    }

    /**
     * @param user   usuario autenticado
     * @param estado estado a filtrar (default COMPLETADO)
     * @return préstamos del cliente en ese estado, del más nuevo al más viejo
     */
    @GetMapping("/mi-historial")
    public ResponseEntity<ApiResponse<List<PrestamoResponse>>> miHistorial(
            @AuthenticationPrincipal JwtAuthenticatedUser user,
            @RequestParam(defaultValue = "COMPLETADO") String estado) {
        return ResponseEntity.ok(ApiResponse.success(
                portalClienteUseCase.historial(user.getClienteId(), estado), "Historial de préstamos obtenido"));
    }
}
