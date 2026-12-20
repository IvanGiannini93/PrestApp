package com.prestapp.web.controller;

import com.prestapp.application.dto.response.ApiResponse;
import com.prestapp.application.dto.response.PrestamistaPublicoResponse;
import com.prestapp.application.usecase.MarcaUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Marca del prestamista del usuario (admin o cliente), para pintar el panel y el portal.
 */
@RestController
@RequestMapping("/api/v1/marca")
@RequiredArgsConstructor
public class MarcaController {

    private final MarcaUseCase marcaUseCase;

    /**
     * @return nombre visible, color y logo del prestamista del usuario
     */
    @GetMapping
    public ResponseEntity<ApiResponse<PrestamistaPublicoResponse>> actual() {
        return ResponseEntity.ok(ApiResponse.success(marcaUseCase.actual(), "Marca obtenida"));
    }
}
