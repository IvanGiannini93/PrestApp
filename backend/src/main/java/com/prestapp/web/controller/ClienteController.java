package com.prestapp.web.controller;

import com.prestapp.application.dto.request.ClienteRequest;
import com.prestapp.application.dto.response.ApiResponse;
import com.prestapp.application.dto.response.ClienteResponse;
import com.prestapp.application.dto.response.InvitacionResponse;
import com.prestapp.application.usecase.ClienteUseCase;
import com.prestapp.application.usecase.InvitacionUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador REST para gestión de clientes.
 * <p>
 * Expone endpoints para registrar, listar y consultar clientes.
 * Acceso restringido a usuarios con rol ADMIN.
 * </p>
 *
 * @author PrestApp Team
 * @version 1.0.0
 */
@RestController
@RequestMapping("/api/v1/clientes")
@RequiredArgsConstructor
public class ClienteController {

    private final ClienteUseCase clienteUseCase;
    private final InvitacionUseCase invitacionUseCase;

    /**
     * Registra un nuevo cliente.
     *
     * @param request DTO con datos del cliente
     * @return cliente registrado con HTTP 201
     */
    @PostMapping
    public ResponseEntity<ApiResponse<ClienteResponse>> registrar(
            @Valid @RequestBody ClienteRequest request) {
        ClienteResponse response = clienteUseCase.registrar(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Cliente registrado exitosamente"));
    }

    /**
     * Lista clientes con paginación.
     *
     * @param page número de página (default 0)
     * @param size tamaño de página (default 10, máximo 1000)
     * @return página de clientes
     */
    @GetMapping
    public ResponseEntity<ApiResponse<Page<ClienteResponse>>> listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Page<ClienteResponse> clientes = clienteUseCase.listarPaginado(Paginacion.de(page, size, Paginacion.MAXIMO_CLIENTES));
        return ResponseEntity.ok(ApiResponse.success(clientes, "Clientes obtenidos exitosamente"));
    }

    /**
     * Obtiene un cliente por su ID.
     *
     * @param id identificador del cliente
     * @return datos del cliente
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ClienteResponse>> obtenerPorId(@PathVariable Long id) {
        ClienteResponse response = clienteUseCase.obtenerPorId(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Cliente obtenido exitosamente"));
    }

    /**
     * Edita los datos de un cliente.
     *
     * @param id      identificador del cliente
     * @param request datos nuevos (los mismos del alta; el email es opcional)
     * @return el cliente actualizado
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ClienteResponse>> actualizar(@PathVariable Long id,
                                                                   @Valid @RequestBody ClienteRequest request) {
        return ResponseEntity.ok(ApiResponse.success(clienteUseCase.actualizar(id, request), "Cliente actualizado"));
    }

    /**
     * Le manda al cliente un enlace de invitación nuevo por mail (el anterior deja de servir).
     *
     * @param id identificador del cliente
     * @return confirmación (el mail sale en segundo plano)
     */
    @PostMapping("/{id}/reenviar-acceso")
    public ResponseEntity<ApiResponse<Void>> reenviarAcceso(@PathVariable Long id) {
        clienteUseCase.reenviarAcceso(id);
        return ResponseEntity.ok(ApiResponse.success(null,
                "Se está enviando un enlace nuevo al mail del cliente; el anterior deja de servir"));
    }

    /**
     * Genera un enlace de invitación nuevo (para mostrar como QR o mandar): anula los anteriores que no se usaron.
     *
     * @param id identificador del cliente
     * @return enlace de un solo uso y su vencimiento
     */
    @PostMapping("/{id}/invitacion")
    public ResponseEntity<ApiResponse<InvitacionResponse>> generarInvitacion(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(invitacionUseCase.generar(id), "Invitación generada"));
    }
}
