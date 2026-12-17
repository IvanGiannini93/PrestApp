package com.prestapp.infrastructure.security;

import com.prestapp.application.port.EmisorTokens;
import com.prestapp.domain.model.enums.Rol;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Proveedor de tokens JWT para autenticación.
 * <p>
 * Genera y valida tokens JWT que contienen el nombre de usuario,
 * rol y opcionalmente el ID del cliente asociado.
 * </p>
 *
 * @author PrestApp Team
 * @version 1.0.0
 */
@Component
public class JwtTokenProvider implements EmisorTokens {

    /** Largo mínimo del secreto HMAC: 256 bits. */
    static final int MIN_SECRET_BYTES = 32;

    private static final String CLAIM_DEBE_CAMBIAR_PASSWORD = "pwdChange";
    private static final String CLAIM_CREDENCIALES_VERSION = "cv";
    private static final String CLAIM_PRESTAMISTA = "pid";

    private final SecretKey secretKey;
    private final long adminExpirationMs;
    private final long clientExpirationMs;

    /**
     * Constructor con inyección de configuración.
     *
     * @param secret             clave secreta para firmar tokens
     * @param adminExpirationMs  tiempo de expiración para admin en milisegundos
     * @param clientExpirationMs tiempo de expiración para cliente en milisegundos
     */
    public JwtTokenProvider(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.admin-expiration-ms}") long adminExpirationMs,
            @Value("${app.jwt.client-expiration-ms}") long clientExpirationMs) {
        byte[] secretBytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "app.jwt.secret (JWT_SECRET) debe tener al menos " + MIN_SECRET_BYTES
                            + " bytes (256 bits); tiene " + secretBytes.length);
        }
        this.secretKey = Keys.hmacShaKeyFor(secretBytes);
        this.adminExpirationMs = adminExpirationMs;
        this.clientExpirationMs = clientExpirationMs;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String emitir(String username, Rol rol, Long prestamistaId, Long clienteId, boolean debeCambiarPassword,
                         int credencialesVersion) {
        return generateToken(username, rol, prestamistaId, clienteId, debeCambiarPassword, credencialesVersion);
    }

    /**
     * Genera un token JWT con el prestamista y la versión de credenciales del usuario.
     *
     * @param username             nombre de usuario
     * @param rol                  rol del usuario
     * @param prestamistaId        prestamista del usuario (claim {@code pid})
     * @param clienteId            ID del cliente (null para admin)
     * @param debeCambiarPassword  si es true, el token solo sirve para cambiar la contraseña
     * @param credencialesVersion  versión de credenciales del usuario al emitir el token
     * @return token JWT firmado
     */
    public String generateToken(String username, Rol rol, Long prestamistaId, Long clienteId,
                                boolean debeCambiarPassword, int credencialesVersion) {
        long expirationMs = (rol == Rol.CLIENTE) ? clientExpirationMs : adminExpirationMs;
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expirationMs);

        JwtBuilder builder = Jwts.builder()
                .subject(username)
                .claim("rol", rol.name())
                .issuedAt(now)
                .expiration(expiration)
                .signWith(secretKey);

        if (prestamistaId != null) {
            builder.claim(CLAIM_PRESTAMISTA, prestamistaId);
        }
        if (clienteId != null) {
            builder.claim("clienteId", clienteId);
        }
        if (debeCambiarPassword) {
            builder.claim(CLAIM_DEBE_CAMBIAR_PASSWORD, true);
        }
        builder.claim(CLAIM_CREDENCIALES_VERSION, credencialesVersion);

        return builder.compact();
    }

    /**
     * Extrae la versión de credenciales con la que se emitió el token.
     *
     * @param token token JWT
     * @return versión de credenciales (0 si el token no la trae)
     */
    public int getCredencialesVersion(String token) {
        Integer version = getClaims(token).get(CLAIM_CREDENCIALES_VERSION, Integer.class);
        return version == null ? 0 : version;
    }

    /**
     * Indica si el token se emitió para un usuario que todavía tiene que cambiar la contraseña.
     *
     * @param token token JWT
     * @return true si el token solo sirve para cambiar la contraseña
     */
    public boolean debeCambiarPassword(String token) {
        return Boolean.TRUE.equals(getClaims(token).get(CLAIM_DEBE_CAMBIAR_PASSWORD, Boolean.class));
    }

    /**
     * Extrae el nombre de usuario del token.
     *
     * @param token token JWT
     * @return nombre de usuario
     */
    public String getUsername(String token) {
        return getClaims(token).getSubject();
    }

    /**
     * Extrae el rol del token.
     *
     * @param token token JWT
     * @return rol del usuario
     */
    public Rol getRol(String token) {
        String rolStr = getClaims(token).get("rol", String.class);
        return Rol.valueOf(rolStr);
    }

    /**
     * Extrae el prestamista del token.
     *
     * @param token token JWT
     * @return ID del prestamista, o null si el token no lo trae
     */
    public Long getPrestamistaId(String token) {
        return getClaims(token).get(CLAIM_PRESTAMISTA, Long.class);
    }

    /**
     * Extrae el ID del cliente del token.
     *
     * @param token token JWT
     * @return ID del cliente o null si es admin
     */
    public Long getClienteId(String token) {
        return getClaims(token).get("clienteId", Long.class);
    }

    /**
     * Valida si un token JWT es válido y no ha expirado.
     *
     * @param token token JWT a validar
     * @return true si el token es válido
     */
    public boolean validateToken(String token) {
        try {
            getClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Obtiene los claims del token.
     *
     * @param token token JWT
     * @return claims del token
     * @throws JwtException si el token es inválido o expirado
     */
    private Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
