package com.prestapp.infrastructure.security;

import com.prestapp.application.security.CurrentUser;
import com.prestapp.domain.model.enums.Rol;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * {@link CurrentUser} sobre el {@code SecurityContext} que arma {@link JwtAuthenticationFilter}.
 */
@Component
public class SecurityContextCurrentUser implements CurrentUser {

    /**
     * {@inheritDoc}
     */
    @Override
    public String username() {
        return usuario().getUsername();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Rol rol() {
        return usuario().getRol();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Long prestamistaId() {
        return usuario().getPrestamistaId();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Long clienteId() {
        return usuario().getClienteId();
    }

    private static JwtAuthenticatedUser usuario() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof JwtAuthenticatedUser usuario) {
            return usuario;
        }
        throw new AuthenticationCredentialsNotFoundException("No hay un usuario autenticado");
    }
}
