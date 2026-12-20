package com.prestapp.web.controller;

import com.prestapp.application.dto.response.ApiResponse;
import com.prestapp.application.dto.response.PrestamistaPublicoResponse;
import com.prestapp.application.usecase.MarcaUseCase;
import com.prestapp.application.usecase.PrestamistaUseCase;
import com.prestapp.domain.model.LogoPrestamista;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/**
 * Datos públicos de un prestamista (sin autenticación).
 */
@RestController
@RequestMapping("/api/v1/prestamistas")
@RequiredArgsConstructor
public class PrestamistaController {

    private final PrestamistaUseCase prestamistaUseCase;
    private final MarcaUseCase marcaUseCase;

    /**
     * Marca (nombre, color y logo) y estado de un prestamista, para mostrar el login.
     *
     * @param slug identificador del prestamista (su subdominio)
     * @return datos públicos; 404 si no existe
     */
    @GetMapping("/{slug}")
    public ResponseEntity<ApiResponse<PrestamistaPublicoResponse>> publico(@PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.success(prestamistaUseCase.publico(slug), "Prestamista encontrado"));
    }

    /**
     * Logo de un prestamista, sin sesión (el login lo muestra). La URL lleva la versión ({@code ?v=}), así que se
     * cachea un año: un logo nuevo tiene otra URL.
     *
     * @param slug identificador del prestamista
     * @return la imagen; 404 si no existe o no tiene logo
     */
    @GetMapping("/{slug}/logo")
    public ResponseEntity<byte[]> logo(@PathVariable String slug) {
        LogoPrestamista logo = marcaUseCase.logoPublico(slug);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(logo.getTipo()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .body(logo.getContenido());
    }
}
