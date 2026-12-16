package com.prestapp.infrastructure.tenant;

import org.hibernate.resource.jdbc.spi.StatementInspector;

/**
 * Corta todo SQL que Hibernate intente ejecutar sin un prestamista en el contexto (ni usuario autenticado, ni
 * {@link ContextoPrestamista}): una operación sin prestamista falla en vez de leer o escribir a ciegas.
 */
public class ExigirPrestamistaStatementInspector implements StatementInspector {

    /**
     * {@inheritDoc}
     */
    @Override
    public String inspect(String sql) {
        if (PrestamistaTenantResolver.prestamistaVigente().isEmpty()) {
            throw new IllegalStateException("Acceso a datos sin prestamista en el contexto: hace falta un usuario "
                    + "autenticado, ContextoPrestamista.de(...) o @OperacionDePlataforma");
        }
        return sql;
    }
}
