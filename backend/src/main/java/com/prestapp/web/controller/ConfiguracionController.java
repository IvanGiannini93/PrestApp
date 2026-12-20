package com.prestapp.web.controller;

import com.prestapp.application.dto.request.ConfiguracionRequest;
import com.prestapp.application.dto.response.ApiResponse;
import com.prestapp.application.dto.response.ConfiguracionResponse;
import com.prestapp.application.dto.response.PrestamistaPublicoResponse;
import com.prestapp.application.usecase.ConfiguracionUseCase;
import com.prestapp.application.usecase.MarcaUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Configuración del prestamista (solo su admin).
 */
@RestController
@RequestMapping("/api/v1/configuracion")
@RequiredArgsConstructor
public class ConfiguracionController {

    private final ConfiguracionUseCase configuracionUseCase;
    private final MarcaUseCase marcaUseCase;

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

    /**
     * Sube (o reemplaza) el logo: PNG, JPG o WebP de hasta 200 KB.
     *
     * @param archivo imagen (parte {@code archivo} del multipart)
     * @return marca con el logo nuevo
     * @throws IOException si no se puede leer el archivo
     */
    @PutMapping(path = "/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PrestamistaPublicoResponse>> subirLogo(@RequestPart("archivo") MultipartFile archivo)
            throws IOException {
        return ResponseEntity.ok(ApiResponse.success(marcaUseCase.subirLogo(archivo.getBytes()), "Logo actualizado"));
    }

    /**
     * @return marca sin logo (vuelven las iniciales)
     */
    @DeleteMapping("/logo")
    public ResponseEntity<ApiResponse<PrestamistaPublicoResponse>> borrarLogo() {
        return ResponseEntity.ok(ApiResponse.success(marcaUseCase.borrarLogo(), "Logo quitado"));
    }
}
