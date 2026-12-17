package com.prestapp.application.port;

/**
 * Un mail listo para enviar.
 *
 * @param remitente nombre visible del remitente (ej. el del prestamista); la dirección es siempre la cuenta SMTP.
 *                  {@code null} o vacío: el remitente configurado tal cual
 * @param destino   dirección de destino
 * @param asunto    asunto
 * @param cuerpo    texto del mail
 */
public record Mail(String remitente, String destino, String asunto, String cuerpo) {
}
