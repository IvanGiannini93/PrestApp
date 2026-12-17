package com.prestapp.web.controller;

import com.prestapp.application.dto.request.ConfiguracionRequest;
import com.prestapp.application.dto.response.ApiResponse;
import com.prestapp.application.dto.response.ConfiguracionResponse;
import com.prestapp.application.usecase.ConfiguracionUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Configuración del prestamista (solo su admin).
 */
@RestController
@RequestMapping("/api/v1/configuracion")
@RequiredArgsConstructor
public class ConfiguracionController {

    private final ConfiguracionUseCase configuracionUseCase;

    /**
     * @return configuración del prestamista del admin
     */
    @GetMapping
    public ResponseEntity<ApiResponse<ConfiguracionResponse>> obtener() {
        return ResponseEntity.ok(ApiResponse.success(configuracionUseCase.obtener(), "Configuración obtenida"));
    }

    /**
     * @param request configuración nueva
     * @return configuración guardada
     */
    @PutMapping
    public ResponseEntity<ApiResponse<ConfiguracionResponse>> actualizar(
            @Valid @RequestBody ConfiguracionRequest request) {
        return ResponseEntity.ok(ApiResponse.success(configuracionUseCase.actualizar(request),
                "Configuración actualizada"));
    }
}
