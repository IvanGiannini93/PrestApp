package com.prestapp.web.controller;

import com.prestapp.application.dto.request.CambiarPasswordRequest;
import com.prestapp.application.dto.request.LoginRequest;
import com.prestapp.application.dto.request.RecuperarPasswordRequest;
import com.prestapp.application.dto.request.ResetPasswordRequest;
import com.prestapp.application.dto.response.ApiResponse;
import com.prestapp.application.dto.response.LoginResponse;
import com.prestapp.application.dto.response.PerfilResponse;
import com.prestapp.application.usecase.AuthUseCase;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador REST de autenticación.
 * <p>
 * Expone endpoints de login y cambio de contraseña.
 * </p>
 *
 * @author PrestApp Team
 * @version 1.0.0
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthUseCase authUseCase;
    private final PrestamistaDelPedido prestamistaDelPedido;

    /**
     * Autentica un usuario y devuelve un token JWT.
     *
     * @param request DTO con credenciales (username y password)
     * @param http    pedido HTTP: el prestamista sale de su subdominio o del campo {@code prestamista}
     * @return respuesta con token JWT, rol y username
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request,
                                                           HttpServletRequest http) {
        String prestamista = prestamistaDelPedido.slug(http, request.getPrestamista());
        return ResponseEntity.ok(ApiResponse.success(authUseCase.login(prestamista, request), "Login exitoso"));
    }

    /**
     * Cambia la contraseña del usuario autenticado.
     *
     * @param request DTO con contraseña actual y nueva
     * @return sesión nueva, sin el cambio de contraseña pendiente
     */
    @PatchMapping("/cambiar-password")
    public ResponseEntity<ApiResponse<LoginResponse>> cambiarPassword(
            @Valid @RequestBody CambiarPasswordRequest request) {
        LoginResponse sesion = authUseCase.cambiarPassword(request);
        return ResponseEntity.ok(ApiResponse.success(sesion, "Contraseña actualizada exitosamente"));
    }

    /**
     * Obtiene el perfil del usuario autenticado.
     *
     * @return datos del perfil
     */
    @GetMapping("/perfil")
    public ResponseEntity<ApiResponse<PerfilResponse>> perfil() {
        PerfilResponse perfil = authUseCase.obtenerPerfil();
        return ResponseEntity.ok(ApiResponse.success(perfil, "Perfil obtenido"));
    }

    /**
     * Solicita la recuperación de contraseña.
     * Envía un código de 6 dígitos al email del usuario.
     *
     * @param request DTO con el username
     * @param http    pedido HTTP: el prestamista sale de su subdominio o del campo {@code prestamista}
     * @return confirmación (siempre exitosa por seguridad)
     */
    @PostMapping("/recuperar-password")
    public ResponseEntity<ApiResponse<Void>> recuperarPassword(
            @Valid @RequestBody RecuperarPasswordRequest request, HttpServletRequest http) {
        try {
            authUseCase.solicitarRecuperacion(prestamistaDelPedido.slug(http, request.getPrestamista()),
                    request.getUsername());
        } catch (Exception e) {
            // No revelar si el usuario existe o no
        }
        return ResponseEntity.ok(ApiResponse.success(null, "Si el usuario existe, recibirá un email con el código de recuperación"));
    }

    /**
     * Resetea la contraseña usando el código de recuperación.
     *
     * @param request DTO con token y nueva contraseña
     * @param http    pedido HTTP: el prestamista sale de su subdominio o del campo {@code prestamista}
     * @return confirmación del reset
     */
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request, HttpServletRequest http) {
        authUseCase.resetearPassword(prestamistaDelPedido.slug(http, request.getPrestamista()), request.getUsername(), request.getToken(), request.getNewPassword());
        return ResponseEntity.ok(ApiResponse.success(null, "Contraseña restablecida exitosamente"));
    }
}
