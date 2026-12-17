package com.prestapp.application.service;

import com.prestapp.application.dto.response.LoginResponse;
import com.prestapp.application.port.EmisorTokens;
import com.prestapp.domain.model.Cliente;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.ClienteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Arma la sesión (token y datos del usuario) de un usuario ya autenticado: login, cambio de contraseña y aceptación
 * de una invitación.
 */
@Component
@RequiredArgsConstructor
public class Sesiones {

    private final EmisorTokens emisorTokens;
    private final ClienteRepository clienteRepository;
    private final ConfiguracionPrestamistas configuraciones;

    /**
     * @param usuario usuario autenticado
     * @return token y datos para el front (rol, nombre para mostrar, prestamista, cambio de contraseña pendiente)
     */
    public LoginResponse emitir(Usuario usuario) {
        boolean debeCambiar = Boolean.TRUE.equals(usuario.getDebeCambiarPassword());
        String token = emisorTokens.emitir(
                usuario.getUsername(),
                usuario.getRol(),
                usuario.getPrestamistaId(),
                usuario.getClienteId(),
                debeCambiar,
                usuario.getCredencialesVersion()
        );

        return LoginResponse.builder()
                .token(token)
                .rol(usuario.getRol().name())
                .username(usuario.getUsername())
                .displayName(nombreParaMostrar(usuario))
                .debeCambiarPassword(debeCambiar)
                .prestamista(usuario.getPrestamistaId() == null ? null
                        : configuraciones.de(usuario.getPrestamistaId()).nombreVisible())
                .build();
    }

    private String nombreParaMostrar(Usuario usuario) {
        if (usuario.getRol() == Rol.SUPERADMIN) {
            return "Plataforma";
        }
        if (usuario.getClienteId() != null) {
            return clienteRepository.findById(usuario.getClienteId())
                    .map(Cliente::getResponsable)
                    .orElse(usuario.getUsername());
        }
        return "Admin";
    }
}
