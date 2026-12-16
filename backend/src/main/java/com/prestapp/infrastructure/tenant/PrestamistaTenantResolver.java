package com.prestapp.infrastructure.tenant;

import com.prestapp.infrastructure.security.JwtAuthenticatedUser;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Le dice a Hibernate de qué prestamista es la sesión que abre: las entidades con {@code @TenantId} se filtran
 * por ese prestamista en cada consulta y lo reciben al insertarse.
 * <p>
 * Orden: el prestamista del usuario autenticado (firmado en el token); si no hay, el de
 * {@link ContextoPrestamista}. El contexto {@link ContextoPrestamista#PLATAFORMA} es la raíz: sin filtro.
 * </p>
 * <p>
 * Hibernate lo consulta al abrir la sesión, también al arrancar (para validar las consultas de los repositorios),
 * así que sin contexto no falla: devuelve {@link #SIN_PRESTAMISTA}, que no coincide con ninguna fila. Ejecutar SQL
 * en esa situación lo corta {@link ExigirPrestamistaStatementInspector}.
 * </p>
 */
@Component
public class PrestamistaTenantResolver implements CurrentTenantIdentifierResolver<Long> {

    /** Tenant de una sesión abierta sin prestamista: no existe, así que no ve ni acepta filas. */
    public static final long SIN_PRESTAMISTA = -1L;

    /**
     * @return el prestamista vigente en el hilo: el del usuario autenticado o, si no hay, el explícito
     */
    public static Optional<Long> prestamistaVigente() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof JwtAuthenticatedUser usuario
                && usuario.getPrestamistaId() != null) {
            return Optional.of(usuario.getPrestamistaId());
        }
        return ContextoPrestamista.actual();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Long resolveCurrentTenantIdentifier() {
        return prestamistaVigente().orElse(SIN_PRESTAMISTA);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean validateExistingCurrentSessions() {
        return false;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isRoot(Long tenantId) {
        return tenantId != null && tenantId == ContextoPrestamista.PLATAFORMA;
    }
}
