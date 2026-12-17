package com.prestapp.application.service;

import com.prestapp.application.config.ConfiguracionDelPrestamista;
import com.prestapp.application.port.Mail;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.repository.PrestamistaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Arma los mails de un prestamista: salen con su nombre visible como remitente (la cuenta SMTP es una sola), con su
 * nombre en el asunto, su firma al pie y enlaces a su subdominio ({@code https://<slug>.<app.tenancy.dominio-base>}).
 * Sin dominio base (desarrollo), los enlaces apuntan a {@code app.url-portal} con {@code ?prestamista=<slug>}.
 */
@Component
public class MailsDelPrestamista {

    private final ConfiguracionPrestamistas configuraciones;
    private final PrestamistaRepository prestamistaRepository;
    private final String dominioBase;
    private final String urlPortal;

    /**
     * @param configuraciones       configuración de cada prestamista (nombre visible y firma)
     * @param prestamistaRepository prestamistas (para el slug)
     * @param dominioBase           dominio de la app sin subdominio ({@code app.tenancy.dominio-base}); vacío = sin
     *                              subdominios
     * @param urlPortal             URL del portal cuando no hay dominio base ({@code app.url-portal})
     */
    public MailsDelPrestamista(ConfiguracionPrestamistas configuraciones,
                               PrestamistaRepository prestamistaRepository,
                               @Value("${app.tenancy.dominio-base:}") String dominioBase,
                               @Value("${app.url-portal:http://localhost:5173}") String urlPortal) {
        this.configuraciones = configuraciones;
        this.prestamistaRepository = prestamistaRepository;
        this.dominioBase = dominioBase == null ? "" : dominioBase.trim().toLowerCase();
        this.urlPortal = urlPortal.endsWith("/") ? urlPortal.substring(0, urlPortal.length() - 1) : urlPortal;
    }

    /**
     * Un mail del prestamista: su nombre como remitente y al comienzo del asunto, y su firma al pie.
     *
     * @param prestamistaId prestamista que lo manda
     * @param destino       dirección de destino
     * @param asunto        asunto (sin el nombre del prestamista)
     * @param texto         cuerpo (sin saludo final ni firma)
     * @return mail listo para enviar
     */
    public Mail mail(long prestamistaId, String destino, String asunto, String texto) {
        ConfiguracionDelPrestamista configuracion = configuraciones.de(prestamistaId);
        String nombre = configuracion.nombreVisible();
        return new Mail(nombre, destino, nombre + " - " + asunto,
                texto + "\n\nSaludos,\n" + configuracion.firma());
    }

    /**
     * Enlace al portal del prestamista.
     *
     * @param prestamistaId prestamista
     * @param ruta          ruta del front, con la barra inicial (ej. {@code /login})
     * @return URL absoluta: {@code https://<slug>.<dominio><ruta>} o, sin dominio base,
     *         {@code <app.url-portal><ruta>?prestamista=<slug>}
     */
    public String enlace(long prestamistaId, String ruta) {
        String slug = prestamistaRepository.findById(prestamistaId)
                .map(Prestamista::getSlug)
                .orElseThrow(() -> new IllegalStateException("No existe el prestamista " + prestamistaId));
        return enlace(slug, ruta);
    }

    /**
     * Enlace al portal de un prestamista, por su slug (sin consultar la base).
     *
     * @param slug slug del prestamista
     * @param ruta ruta del front, con la barra inicial (ej. {@code /login})
     * @return URL absoluta, como {@link #enlace(long, String)}
     */
    public String enlace(String slug, String ruta) {
        if (dominioBase.isEmpty()) {
            return urlPortal + ruta + "?prestamista=" + slug;
        }
        return "https://" + slug + "." + dominioBase + ruta;
    }

    /**
     * Mail de bienvenida al admin de un prestamista nuevo, con su contraseña temporal.
     *
     * @param prestamistaId prestamista nuevo
     * @param destino       mail del admin
     * @param responsable   nombre de la persona, para el saludo (opcional)
     * @param username      usuario del admin
     * @param password      contraseña temporal (se cambia en el primer ingreso)
     * @return mail listo para enviar
     */
    public Mail bienvenidaAdmin(long prestamistaId, String destino, String responsable, String username,
                                String password) {
        String saludo = responsable == null || responsable.isBlank() ? "" : "Hola " + responsable.trim() + ",\n\n";
        return mail(prestamistaId, destino, "Tu cuenta",
                saludo + "Ya podés administrar tus préstamos en " + enlace(prestamistaId, "/login") + "\n\n"
                        + "Usuario: " + username + "\n"
                        + "Contraseña temporal: " + password + "\n\n"
                        + "Al ingresar por primera vez te vamos a pedir que la cambies.");
    }
}
