package com.prestapp.web.controller;

import com.prestapp.application.dto.request.AceptarInvitacionRequest;
import com.prestapp.application.dto.response.ApiResponse;
import com.prestapp.application.dto.response.InvitacionPublicaResponse;
import com.prestapp.application.dto.response.LoginResponse;
import com.prestapp.application.usecase.InvitacionUseCase;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Invitaciones de clientes (públicas: el token es la credencial). Abiertas en un subdominio, tienen que ser de ese
 * prestamista; sin subdominio (app mobile), la respuesta dice de qué prestamista son.
 */
@RestController
@RequestMapping("/api/v1/invitaciones")
@RequiredArgsConstructor
public class InvitacionController {

    private final InvitacionUseCase invitacionUseCase;
    private final PrestamistaDelPedido prestamistaDelPedido;

    /**
     * @param token token del enlace
     * @param http  pedido (subdominio)
     * @return prestamista y usuario de la invitación; 404 si no sirve
     */
    @GetMapping("/{token}")
    public ResponseEntity<ApiResponse<InvitacionPublicaResponse>> ver(@PathVariable String token,
                                                                      HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.success(
                invitacionUseCase.ver(token, prestamistaDelPedido.subdominio(http)), "Invitación vigente"));
    }

    /**
     * @param token   token del enlace
     * @param request contraseña elegida
     * @param http    pedido (subdominio)
     * @return sesión del cliente
     */
    @PostMapping("/{token}/aceptar")
    public ResponseEntity<ApiResponse<LoginResponse>> aceptar(@PathVariable String token,
                                                              @Valid @RequestBody AceptarInvitacionRequest request,
                                                              HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.success(
                invitacionUseCase.aceptar(token, prestamistaDelPedido.subdominio(http), request.getPassword()),
                "Bienvenido"));
    }
}
