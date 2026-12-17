package com.prestapp.infrastructure.security;

import com.prestapp.application.exception.PrestamistaSuspendidoException;
import com.prestapp.application.tenant.DominioBase;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.model.enums.EstadoPrestamista;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.PrestamistaRepository;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.infrastructure.tenant.ContextoPrestamista;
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
import java.util.Optional;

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
    /** Atributo del request con el mensaje del 401, cuando hay uno más preciso que el genérico. */
    static final String ATRIBUTO_MOTIVO_401 = "prestapp.motivo401";
    static final String MENSAJE_PRESTAMISTA_SUSPENDIDO = PrestamistaSuspendidoException.MENSAJE;
    static final String MENSAJE_OTRO_SUBDOMINIO = "La sesión es de otro prestamista. Iniciá sesión en este.";

    private final UsuarioRepository usuarioRepository;
    private final PrestamistaRepository prestamistaRepository;
    private final DominioBase dominioBase;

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

        if (token != null && jwtTokenProvider.validateToken(token) && tokenVigente(request, token)) {
            String username = jwtTokenProvider.getUsername(token);
            Rol rol = jwtTokenProvider.getRol(token);
            Long prestamistaId = jwtTokenProvider.getPrestamistaId(token);
            Long clienteId = jwtTokenProvider.getClienteId(token);

            // Con el cambio de contraseña pendiente, el token no lleva el rol: solo sirve para endpoints
            // que piden únicamente estar autenticado (cambiar la contraseña, ver el perfil).
            String authority = jwtTokenProvider.debeCambiarPassword(token)
                    ? AUTHORITY_CAMBIO_PASSWORD_PENDIENTE
                    : "ROLE_" + rol.name();
            List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority(authority));

            JwtAuthenticatedUser principal = new JwtAuthenticatedUser(username, rol, prestamistaId, clienteId);

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(principal, null, authorities);

            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        filterChain.doFilter(request, response);
    }

    /**
     * El token vale si trae prestamista, ese prestamista está activo, el pedido no llega por el subdominio de otro y
     * el usuario existe en él sin haber cambiado la contraseña después de emitirlo. Todavía no hay usuario en el
     * contexto de seguridad: la lectura se hace con el prestamista del token.
     */
    private boolean tokenVigente(HttpServletRequest request, String token) {
        Long prestamistaId = jwtTokenProvider.getPrestamistaId(token);
        String subdominio = dominioBase.subdominio(request.getServerName());
        if (prestamistaId == null) {
            return jwtTokenProvider.getRol(token) == Rol.SUPERADMIN
                    && delSubdominio(request, subdominio, Prestamista.SLUG_PLATAFORMA)
                    && superadminVigente(token);
        }
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(prestamistaId)) {
            Optional<Prestamista> prestamista = prestamistaRepository.findById(prestamistaId);
            return prestamistaActivo(request, prestamista)
                    && delSubdominio(request, subdominio, prestamista.get().getSlug())
                    && credencialesVigentes(prestamistaId, token);
        }
    }

    /**
     * Como en el login, el subdominio del pedido (si tiene) tiene que ser el del token: una sesión de un prestamista
     * no opera en el subdominio de otro. Sin subdominio (localhost, app mobile) no hay nada que comparar.
     */
    private static boolean delSubdominio(HttpServletRequest request, String subdominio, String slugDelToken) {
        if (subdominio == null || subdominio.equals(slugDelToken)) {
            return true;
        }
        request.setAttribute(ATRIBUTO_MOTIVO_401, MENSAJE_OTRO_SUBDOMINIO);
        return false;
    }

    /**
     * Token sin prestamista: solo el del superadmin, con sus credenciales vigentes (se busca en el contexto de
     * plataforma, porque no pertenece a ningún prestamista).
     */
    private boolean superadminVigente(String token) {
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.plataforma()) {
            return usuarioRepository.findSuperadmin(jwtTokenProvider.getUsername(token))
                    .map(usuario -> usuario.getCredencialesVersion() == jwtTokenProvider.getCredencialesVersion(token))
                    .orElse(false);
        }
    }

    private boolean credencialesVigentes(Long prestamistaId, String token) {
        return usuarioRepository.findByPrestamistaIdAndUsername(prestamistaId, jwtTokenProvider.getUsername(token))
                .map(usuario -> usuario.getCredencialesVersion() == jwtTokenProvider.getCredencialesVersion(token))
                .orElse(false);
    }

    /**
     * Un prestamista suspendido no opera: el token de cualquiera de sus usuarios deja de valer, y la respuesta
     * 401 lo explica.
     */
    private static boolean prestamistaActivo(HttpServletRequest request, Optional<Prestamista> prestamista) {
        if (prestamista.isEmpty()) {
            return false;
        }
        boolean activo = prestamista.get().getEstado() == EstadoPrestamista.ACTIVO;
        if (!activo) {
            request.setAttribute(ATRIBUTO_MOTIVO_401, MENSAJE_PRESTAMISTA_SUSPENDIDO);
        }
        return activo;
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
