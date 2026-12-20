package com.prestapp.application.port;

/**
 * Un mail listo para enviar.
 *
 * @param remitente nombre visible del remitente (ej. el del prestamista); la dirección es siempre la cuenta SMTP.
 *                  {@code null} o vacío: el remitente configurado tal cual
 * @param destino   dirección de destino
 * @param asunto    asunto
 * @param cuerpo    texto del mail (la versión en texto plano, con los enlaces escritos)
 * @param html      el mismo mail con formato (botón y color del prestamista); {@code null}: solo texto
 */
public record Mail(String remitente, String destino, String asunto, String cuerpo, String html) {

    /**
     * Un mail solo de texto.
     */
    public Mail(String remitente, String destino, String asunto, String cuerpo) {
        this(remitente, destino, asunto, cuerpo, null);
    }
}
