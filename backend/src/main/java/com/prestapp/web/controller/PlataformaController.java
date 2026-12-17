package com.prestapp.web.controller;

import com.prestapp.application.dto.request.CrearPrestamistaRequest;
import com.prestapp.application.dto.request.EditarPrestamistaRequest;
import com.prestapp.application.dto.response.ApiResponse;
import com.prestapp.application.dto.response.PrestamistaPlataformaResponse;
import com.prestapp.application.usecase.CrearPrestamistaUseCase;
import com.prestapp.application.usecase.PlataformaUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Administración de prestamistas desde el panel de la plataforma (solo SUPERADMIN).
 */
@RestController
@RequestMapping("/api/v1/plataforma/prestamistas")
@RequiredArgsConstructor
public class PlataformaController {

    private final PlataformaUseCase plataformaUseCase;
    private final CrearPrestamistaUseCase crearPrestamistaUseCase;

    /**
     * @return prestamistas con sus métricas
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<PrestamistaPlataformaResponse>>> listar() {
        return ResponseEntity.ok(ApiResponse.success(plataformaUseCase.listar(), "Prestamistas obtenidos"));
    }

    /**
     * @param request nombre, slug y mail del admin
     * @return prestamista creado
     */
    @PostMapping
    public ResponseEntity<ApiResponse<PrestamistaPlataformaResponse>> crear(
            @Valid @RequestBody CrearPrestamistaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(crearPrestamistaUseCase.crear(request), "Prestamista creado"));
    }

    /**
     * @param id      prestamista
     * @param request nombre nuevo
     * @return prestamista actualizado
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<PrestamistaPlataformaResponse>> editar(
            @PathVariable Long id, @Valid @RequestBody EditarPrestamistaRequest request) {
        return ResponseEntity.ok(ApiResponse.success(plataformaUseCase.editar(id, request), "Prestamista actualizado"));
    }

    /**
     * @param id prestamista
     * @return prestamista suspendido
     */
    @PostMapping("/{id}/suspender")
    public ResponseEntity<ApiResponse<PrestamistaPlataformaResponse>> suspender(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(plataformaUseCase.suspender(id), "Prestamista suspendido"));
    }

    /**
     * @param id prestamista
     * @return prestamista reactivado
     */
    @PostMapping("/{id}/reactivar")
    public ResponseEntity<ApiResponse<PrestamistaPlataformaResponse>> reactivar(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(plataformaUseCase.reactivar(id), "Prestamista reactivado"));
    }

    /**
     * @param id prestamista
     * @return respuesta vacía: el mail sale en segundo plano
     */
    @PostMapping("/{id}/reenviar-acceso")
    public ResponseEntity<ApiResponse<Void>> reenviarAcceso(@PathVariable Long id) {
        plataformaUseCase.reenviarAccesoAdmin(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Acceso reenviado al admin"));
    }
}
