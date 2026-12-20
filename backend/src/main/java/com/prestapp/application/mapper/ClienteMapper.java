package com.prestapp.application.mapper;

import com.prestapp.application.dto.request.ClienteRequest;
import com.prestapp.application.dto.response.ClienteResponse;
import com.prestapp.domain.model.Cliente;
import com.prestapp.domain.model.enums.AccesoCliente;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Mapper para conversión entre entidad Cliente y DTOs.
 */
@Component
public class ClienteMapper {

    /**
     * Convierte un DTO de request a entidad de dominio.
     */
    public Cliente toEntity(ClienteRequest request) {
        return Cliente.builder()
                .nombre(request.getNombre())
                .apellido(request.getApellido())
                .documento(request.getDocumento())
                .razonSocial(request.getRazonSocial())
                .responsable(request.getNombre() + " " + request.getApellido())
                .telefono(request.getTelefono())
                .email(emailOpcional(request.getEmail()))
                .build();
    }

    /**
     * Copia al cliente los datos editables del request (todos los del alta).
     *
     * @param cliente cliente a modificar
     * @param request datos nuevos
     */
    public void actualizar(Cliente cliente, ClienteRequest request) {
        cliente.setNombre(request.getNombre());
        cliente.setApellido(request.getApellido());
        cliente.setDocumento(request.getDocumento());
        cliente.setRazonSocial(request.getRazonSocial());
        cliente.setResponsable(request.getNombre() + " " + request.getApellido());
        cliente.setTelefono(request.getTelefono());
        cliente.setEmail(emailOpcional(request.getEmail()));
    }

    /**
     * @param email email escrito (puede venir vacío)
     * @return el email sin espacios, o null si no hay
     */
    public static String emailOpcional(String email) {
        return email == null || email.isBlank() ? null : email.trim();
    }

    /**
     * Convierte una entidad de dominio a DTO de response.
     */
    public ClienteResponse toResponse(Cliente cliente) {
        return toResponse(cliente, null, null);
    }

    /**
     * Convierte una entidad de dominio a DTO de response, con el estado de su acceso al portal.
     *
     * @param cliente      cliente
     * @param acceso       estado del acceso (null si no se calculó)
     * @param ultimoAcceso último ingreso al portal (null si nunca entró)
     * @return DTO del cliente
     */
    public ClienteResponse toResponse(Cliente cliente, AccesoCliente acceso, LocalDateTime ultimoAcceso) {
        String nombreCompleto = nombreCompleto(cliente);
        return ClienteResponse.builder()
                .id(cliente.getId())
                .nombre(cliente.getNombre())
                .apellido(cliente.getApellido())
                .nombreCompleto(nombreCompleto)
                .documento(cliente.getDocumento())
                .telefono(cliente.getTelefono())
                .email(cliente.getEmail())
                .razonSocial(cliente.getRazonSocial())
                .createdAt(cliente.getCreatedAt())
                .acceso(acceso != null ? acceso.name() : null)
                .ultimoAcceso(ultimoAcceso)
                .build();
    }

    /**
     * Nombre del cliente en toda la app: «Nombre Apellido»; si no tiene, su responsable o su razón social.
     *
     * @param cliente cliente
     * @return su nombre para mostrar
     */
    public static String nombreCompleto(Cliente cliente) {
        if (cliente.getNombre() != null && cliente.getApellido() != null) {
            return cliente.getNombre() + " " + cliente.getApellido();
        }
        if (cliente.getResponsable() != null) {
            return cliente.getResponsable();
        }
        return cliente.getRazonSocial() != null ? cliente.getRazonSocial() : "Sin nombre";
    }
}
