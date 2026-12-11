package com.prestapp.application.port;

/**
 * Envío de mails desde los use cases. La implementación ({@code infrastructure.external.EmailService})
 * decide el transporte (SMTP), los reintentos y el hilo.
 */
public interface EnvioMail {

    /**
     * Programa un mail que sale en segundo plano cuando confirma la transacción en curso (y no sale si hace
     * rollback); sin transacción, sale enseguida. Nunca lanza: un fallo queda en el log.
     *
     * @param destino dirección de destino
     * @param asunto  asunto
     * @param cuerpo  texto del mail
     */
    void enviarDespuesDelCommit(String destino, String asunto, String cuerpo);
}
