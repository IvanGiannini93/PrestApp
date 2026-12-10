package com.prestapp.web.controller;

import com.prestapp.application.dto.request.AnularPagoRequest;
import com.prestapp.application.dto.request.PagoRequest;
import com.prestapp.application.dto.response.ApiResponse;
import com.prestapp.application.dto.response.PagoResponse;
import com.prestapp.application.usecase.PagoUseCase;
import com.prestapp.infrastructure.security.JwtAuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Pagos de cuotas: registrar, anular y consultar (solo admin).
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PagoController {

    private final PagoUseCase pagoUseCase;

    /**
     * Registra el pago de una cuota por su monto completo.
     *
     * @param cuotaId ID de la cuota
     * @param request medio de pago
     * @param user    admin autenticado
     * @return pago registrado (201)
     */
    @PostMapping("/cuotas/{cuotaId}/pagos")
    public ResponseEntity<ApiResponse<PagoResponse>> registrar(
            @PathVariable Long cuotaId,
            @Valid @RequestBody PagoRequest request,
            @AuthenticationPrincipal JwtAuthenticatedUser user) {
        PagoResponse response = pagoUseCase.registrarPago(cuotaId, request.getMedioPago(), user.getUsername());
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Pago registrado exitosamente"));
    }

    /**
     * Anula un pago y revierte la cuota y el saldo del préstamo.
     *
     * @param pagoId  ID del pago
     * @param request motivo de la anulación
     * @param user    admin autenticado
     * @return pago anulado
     */
    @PostMapping("/pagos/{pagoId}/anular")
    public ResponseEntity<ApiResponse<PagoResponse>> anular(
            @PathVariable Long pagoId,
            @Valid @RequestBody AnularPagoRequest request,
            @AuthenticationPrincipal JwtAuthenticatedUser user) {
        PagoResponse response = pagoUseCase.anularPago(pagoId, request.getMotivo(), user.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Pago anulado"));
    }

    /**
     * Lista los pagos (vigentes y anulados) de un préstamo.
     *
     * @param prestamoId ID del préstamo
     * @return pagos, del más reciente al más antiguo
     */
    @GetMapping("/prestamos/{prestamoId}/pagos")
    public ResponseEntity<ApiResponse<List<PagoResponse>>> listar(@PathVariable Long prestamoId) {
        return ResponseEntity.ok(ApiResponse.success(pagoUseCase.listarPorPrestamo(prestamoId), "Pagos del préstamo"));
    }
}
