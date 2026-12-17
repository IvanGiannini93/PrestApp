package com.prestapp.web.controller;

import com.prestapp.application.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Prestamista al que apunta un pedido público (login, recuperación de contraseña), como slug.
 * <ul>
 *   <li>Web: el subdominio del {@code Host} ({@code garcia.<app.tenancy.dominio-base>} → {@code garcia}).</li>
 *   <li>App mobile (una sola app para todos): el campo explícito {@code prestamista} del request.</li>
 *   <li>Si vienen los dos, tienen que coincidir.</li>
 *   <li>Sin ninguno (por ejemplo {@code localhost} en desarrollo): {@code app.tenancy.prestamista-por-defecto}, que en
 *       producción está vacío.</li>
 * </ul>
 */
@Component
public class PrestamistaDelPedido {

    private final String dominioBase;
    private final String porDefecto;

    /**
     * @param dominioBase dominio de la app sin subdominio (ej. {@code prestapp.com.ar}); vacío = sin subdominios
     * @param porDefecto  slug para pedidos sin subdominio ni campo explícito; vacío = obligatorio indicarlo
     */
    public PrestamistaDelPedido(@Value("${app.tenancy.dominio-base:}") String dominioBase,
                                @Value("${app.tenancy.prestamista-por-defecto:}") String porDefecto) {
        this.dominioBase = normalizar(dominioBase);
        this.porDefecto = normalizar(porDefecto);
    }

    /**
     * @param request   pedido HTTP (se lee su {@code Host})
     * @param explicito campo {@code prestamista} del body (puede ser null)
     * @return slug del prestamista, o null si el pedido no indica ninguno y no hay uno por defecto
     * @throws BusinessException si el subdominio y el campo explícito no coinciden
     */
    public String slug(HttpServletRequest request, String explicito) {
        String delHost = subdominio(request.getServerName());
        String delBody = normalizar(explicito);
        if (delHost != null && delBody != null && !delHost.equals(delBody)) {
            throw new BusinessException("El prestamista indicado no coincide con el del dominio");
        }
        if (delHost != null) {
            return delHost;
        }
        return delBody != null ? delBody : porDefecto;
    }

    /**
     * Solo el subdominio del {@code Host} (sin campo explícito ni prestamista por defecto).
     *
     * @param request pedido HTTP
     * @return slug del subdominio, o {@code null} si el host no tiene (app mobile, localhost)
     */
    public String subdominio(HttpServletRequest request) {
        return subdominio(request.getServerName());
    }

    private String subdominio(String host) {
        if (dominioBase == null || host == null) {
            return null;
        }
        String nombre = host.toLowerCase(Locale.ROOT);
        String sufijo = "." + dominioBase;
        if (!nombre.endsWith(sufijo)) {
            return null;
        }
        String subdominio = nombre.substring(0, nombre.length() - sufijo.length());
        return subdominio.isEmpty() || subdominio.contains(".") ? null : subdominio;
    }

    private static String normalizar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim().toLowerCase(Locale.ROOT);
    }
}
