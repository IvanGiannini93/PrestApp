package com.prestapp;

import static com.prestapp.TestDatos.PRESTAMISTA_INICIAL;

import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.infrastructure.security.JwtTokenProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Tokens JWT para los tests de API, sin depender de la contraseña de un usuario de la base.
 * <p>
 * El filtro JWT exige que el usuario exista y que su versión de credenciales coincida,
 * así que el helper crea el usuario si hace falta y firma con su versión actual.
 * Disponible en los tests anotados con {@link IntegrationTest}.
 * </p>
 */
@Component
public class TestTokens {

    private static final String ADMIN_TESTS = "admin-tests";

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private UsuarioRepository usuarioRepository;

    /**
     * Header {@code Authorization} de un admin.
     *
     * @return valor del header, con el prefijo Bearer
     */
    public String admin() {
        return bearer(usuario(ADMIN_TESTS, Rol.ADMIN, null));
    }

    /**
     * Header {@code Authorization} de un cliente.
     *
     * @param username  usuario del cliente
     * @param clienteId id del cliente
     * @return valor del header, con el prefijo Bearer
     */
    public String cliente(String username, Long clienteId) {
        return bearer(usuario(username, Rol.CLIENTE, clienteId));
    }

    private Usuario usuario(String username, Rol rol, Long clienteId) {
        return usuarioRepository.findByPrestamistaIdAndUsername(PRESTAMISTA_INICIAL, username).orElseGet(() -> usuarioRepository.save(
                Usuario.builder()
                        .prestamistaId(PRESTAMISTA_INICIAL)
                        .username(username)
                        .password("sin-login")
                        .rol(rol)
                        .clienteId(clienteId)
                        .build()));
    }

    private String bearer(Usuario usuario) {
        return "Bearer " + jwtTokenProvider.generateToken(usuario.getUsername(), usuario.getRol(),
                usuario.getPrestamistaId(), usuario.getClienteId(), false, usuario.getCredencialesVersion());
    }
}
