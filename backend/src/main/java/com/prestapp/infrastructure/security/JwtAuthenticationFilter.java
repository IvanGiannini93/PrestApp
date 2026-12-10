package com.prestapp.infrastructure.security;

import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Filtro de autenticación JWT.
 * <p>
 * Intercepta cada request HTTP, extrae el token JWT del header Authorization,
 * lo valida y establece el contexto de seguridad de Spring Security.
 * </p>
 *
 * @author PrestApp Team
 * @version 1.0.0
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";
    static final String AUTHORITY_CAMBIO_PASSWORD_PENDIENTE = "CAMBIO_PASSWORD_PENDIENTE";

    private final JwtTokenProvider jwtTokenProvider;
    private final UsuarioRepository usuarioRepository;

    /**
     * Filtra cada request para validar el token JWT.
     *
     * @param request     solicitud HTTP
     * @param response    respuesta HTTP
     * @param filterChain cadena de filtros
     * @throws ServletException si ocurre un error de servlet
     * @throws IOException      si ocurre un error de I/O
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String token = extractToken(request);

        if (token != null && jwtTokenProvider.validateToken(token) && credencialesVigentes(token)) {
            String username = jwtTokenProvider.getUsername(token);
            Rol rol = jwtTokenProvider.getRol(token);
            Long clienteId = jwtTokenProvider.getClienteId(token);

            // Con el cambio de contraseña pendiente, el token no lleva el rol: solo sirve para endpoints
            // que piden únicamente estar autenticado (cambiar la contraseña, ver el perfil).
            String authority = jwtTokenProvider.debeCambiarPassword(token)
                    ? AUTHORITY_CAMBIO_PASSWORD_PENDIENTE
                    : "ROLE_" + rol.name();
            List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority(authority));

            JwtAuthenticatedUser principal = new JwtAuthenticatedUser(username, rol, clienteId);

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(principal, null, authorities);

            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        filterChain.doFilter(request, response);
    }

    /**
     * El token sigue valiendo solo si el usuario existe y no cambió su contraseña después de emitirlo.
     */
    private boolean credencialesVigentes(String token) {
        return usuarioRepository.findByUsername(jwtTokenProvider.getUsername(token))
                .map(usuario -> usuario.getCredencialesVersion() == jwtTokenProvider.getCredencialesVersion(token))
                .orElse(false);
    }

    /**
     * Extrae el token JWT del header Authorization.
     *
     * @param request solicitud HTTP
     * @return token JWT o null si no está presente
     */
    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader(AUTHORIZATION_HEADER);
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith(BEARER_PREFIX)) {
            return bearerToken.substring(BEARER_PREFIX.length());
        }
        return null;
    }
}
