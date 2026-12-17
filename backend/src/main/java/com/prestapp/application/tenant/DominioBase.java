package com.prestapp.application.tenant;

import com.prestapp.domain.model.Prestamista;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Dominio de la app sin subdominio ({@code app.tenancy.dominio-base}, ej. {@code prestapp.com.ar}): cada prestamista
 * entra por {@code <slug>.<dominio>}. Vacío (desarrollo) = sin subdominios. Es el único lugar que interpreta hosts y
 * arma URLs de prestamistas.
 */
@Component
public class DominioBase {

    private final String valor;

    /**
     * @param valor dominio base; vacío = sin subdominios
     */
    public DominioBase(@Value("${app.tenancy.dominio-base:}") String valor) {
        this.valor = valor == null ? "" : valor.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * @return si hay dominio base (producción)
     */
    public boolean configurado() {
        return !valor.isEmpty();
    }

    /**
     * @param host host o dominio recibido
     * @return si es el dominio base mismo, sin subdominio
     */
    public boolean esElDominio(String host) {
        return configurado() && host != null && valor.equals(host.trim().toLowerCase(Locale.ROOT));
    }

    /**
     * Subdominio de primer nivel del host: {@code garcia.<dominio>} → {@code garcia}.
     *
     * @param host host o dominio recibido
     * @return slug del subdominio; {@code null} sin dominio base, si el host es de otro dominio, es el dominio base
     *         o tiene más de un nivel ({@code a.garcia.<dominio>})
     */
    public String subdominio(String host) {
        if (!configurado() || host == null) {
            return null;
        }
        String nombre = host.trim().toLowerCase(Locale.ROOT);
        String sufijo = "." + valor;
        if (!nombre.endsWith(sufijo)) {
            return null;
        }
        String subdominio = nombre.substring(0, nombre.length() - sufijo.length());
        return subdominio.isEmpty() || subdominio.contains(".") ? null : subdominio;
    }

    /**
     * @param slug slug del prestamista (o el del panel, {@link Prestamista#SLUG_PLATAFORMA})
     * @param ruta ruta del front, con la barra inicial (ej. {@code /login})
     * @return {@code https://<slug>.<dominio><ruta>}
     * @throws IllegalStateException sin dominio base
     */
    public String url(String slug, String ruta) {
        if (!configurado()) {
            throw new IllegalStateException("Sin dominio base no hay URL por subdominio");
        }
        return "https://" + slug + "." + valor + ruta;
    }
}
