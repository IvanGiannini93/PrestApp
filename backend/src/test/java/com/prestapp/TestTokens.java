package com.prestapp;

import com.prestapp.domain.model.enums.Rol;
import com.prestapp.infrastructure.security.JwtTokenProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Tokens JWT para los tests de API, sin depender de la contraseña de un usuario de la base.
 * Disponible en los tests anotados con {@link IntegrationTest} (se registra con {@code @Import}).
 */
@Component
public class TestTokens {

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    /**
     * Header {@code Authorization} de un admin.
     *
     * @return valor del header, con el prefijo Bearer
     */
    public String admin() {
        return "Bearer " + jwtTokenProvider.generateToken("admin-tests", Rol.ADMIN, null);
    }

    /**
     * Header {@code Authorization} de un cliente.
     *
     * @param username  usuario del cliente
     * @param clienteId id del cliente
     * @return valor del header, con el prefijo Bearer
     */
    public String cliente(String username, Long clienteId) {
        return "Bearer " + jwtTokenProvider.generateToken(username, Rol.CLIENTE, clienteId);
    }
}
