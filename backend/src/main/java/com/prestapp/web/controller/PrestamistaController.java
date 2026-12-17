package com.prestapp.web.controller;

import com.prestapp.application.dto.response.ApiResponse;
import com.prestapp.application.dto.response.PrestamistaPublicoResponse;
import com.prestapp.application.usecase.PrestamistaUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Datos públicos de un prestamista (sin autenticación).
 */
@RestController
@RequestMapping("/api/v1/prestamistas")
@RequiredArgsConstructor
public class PrestamistaController {

    private final PrestamistaUseCase prestamistaUseCase;

    /**
     * Nombre y estado de un prestamista, para mostrar el login con su marca.
     *
     * @param slug identificador del prestamista (su subdominio)
     * @return datos públicos; 404 si no existe
     */
    @GetMapping("/{slug}")
    public ResponseEntity<ApiResponse<PrestamistaPublicoResponse>> publico(@PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.success(prestamistaUseCase.publico(slug), "Prestamista encontrado"));
    }
}
