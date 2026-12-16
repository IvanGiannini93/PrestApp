package com.prestapp.infrastructure.security;

import com.prestapp.domain.model.enums.Rol;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * El usuario actual sale del contexto de seguridad; sin usuario autenticado no hay datos (401).
 */
class SecurityContextCurrentUserTest {

    private final SecurityContextCurrentUser currentUser = new SecurityContextCurrentUser();

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void devuelveLosDatosDelUsuarioAutenticado() {
        autenticar(new JwtAuthenticatedUser("cliente@test.com", Rol.CLIENTE, 7L, 42L));

        assertThat(currentUser.username()).isEqualTo("cliente@test.com");
        assertThat(currentUser.rol()).isEqualTo(Rol.CLIENTE);
        assertThat(currentUser.prestamistaId()).isEqualTo(7L);
        assertThat(currentUser.clienteId()).isEqualTo(42L);
    }

    @Test
    void sinUsuarioAutenticadoLanzaErrorDeAutenticacion() {
        assertThatThrownBy(currentUser::clienteId).isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }

    @Test
    void conUnPrincipalQueNoEsDelJwtLanzaErrorDeAutenticacion() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("anonimo", null, List.of()));

        assertThatThrownBy(currentUser::username).isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }

    private static void autenticar(JwtAuthenticatedUser usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, List.of()));
    }
}
