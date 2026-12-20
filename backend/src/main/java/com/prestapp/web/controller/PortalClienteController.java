package com.prestapp.web.controller;

import com.prestapp.application.dto.response.ApiResponse;
import com.prestapp.application.dto.response.ContactoPrestamistaResponse;
import com.prestapp.application.dto.response.CuotaResponse;
import com.prestapp.application.dto.response.PagoClienteResponse;
import com.prestapp.application.dto.response.PrestamoResponse;
import com.prestapp.application.usecase.PortalClienteUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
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
     * @return préstamos vigentes (activos o en mora) del cliente
     */
    @GetMapping("/mi-prestamo")
    public ResponseEntity<ApiResponse<List<PrestamoResponse>>> misPrestamosActivos() {
        return ResponseEntity.ok(ApiResponse.success(
                portalClienteUseCase.prestamosVigentes(), "Préstamos vigentes obtenidos"));
    }

    /**
     * @param id   ID del préstamo
     * @return detalle del préstamo con cuotas (404 si no existe o es de otro cliente)
     */
    @GetMapping("/mi-prestamo/{id}")
    public ResponseEntity<ApiResponse<PrestamoResponse>> miPrestamoDetalle(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(
                portalClienteUseCase.detallePrestamo(id), "Detalle del préstamo obtenido"));
    }

    /**
     * @return cuotas impagas, ordenadas por fecha de vencimiento
     */
    @GetMapping("/mis-cuotas")
    public ResponseEntity<ApiResponse<List<CuotaResponse>>> misCuotasPendientes() {
        return ResponseEntity.ok(ApiResponse.success(
                portalClienteUseCase.cuotasPendientes(), "Cuotas pendientes obtenidas"));
    }

    /**
     * @param estado estado a filtrar (default COMPLETADO)
     * @return préstamos del cliente en ese estado, del más nuevo al más viejo
     */
    @GetMapping("/mi-historial")
    public ResponseEntity<ApiResponse<List<PrestamoResponse>>> miHistorial(
            @RequestParam(defaultValue = "COMPLETADO") String estado) {
        return ResponseEntity.ok(ApiResponse.success(
                portalClienteUseCase.historial(estado), "Historial de préstamos obtenido"));
    }

    /**
     * Pagos del cliente, también los anulados.
     *
     * @return sus pagos, del más reciente al más viejo
     */
    @GetMapping("/mis-pagos")
    public ResponseEntity<ApiResponse<List<PagoClienteResponse>>> misPagos() {
        return ResponseEntity.ok(ApiResponse.success(portalClienteUseCase.pagos(), "Pagos obtenidos"));
    }

    /**
     * Contacto y alias de pago del prestamista del cliente.
     *
     * @return nombre, teléfono y alias
     */
    @GetMapping("/mi-prestamista")
    public ResponseEntity<ApiResponse<ContactoPrestamistaResponse>> miPrestamista() {
        return ResponseEntity.ok(ApiResponse.success(portalClienteUseCase.contacto(), "Contacto del prestamista"));
    }
}
