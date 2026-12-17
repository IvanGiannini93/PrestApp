package com.prestapp.application.service;

import com.prestapp.application.dto.response.InvitacionResponse;
import com.prestapp.domain.model.Cliente;
import com.prestapp.domain.model.Invitacion;
import com.prestapp.domain.repository.InvitacionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Crea invitaciones de clientes: un token aleatorio de un solo uso (se guarda solo su hash) con vencimiento, y el
 * enlace {@code /invitacion/<token>} en el subdominio del prestamista. Las fechas van en UTC, para no depender de la
 * zona del prestamista.
 */
@Component
public class Invitaciones {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int BYTES_TOKEN = 32;

    private final InvitacionRepository invitacionRepository;
    private final MailsDelPrestamista mails;
    private final Clock clock;
    private final int diasValidez;

    /**
     * @param invitacionRepository invitaciones
     * @param mails                para el enlace al subdominio del prestamista
     * @param clock                reloj
     * @param diasValidez          días hasta que vence ({@code app.invitaciones.dias-validez})
     */
    public Invitaciones(InvitacionRepository invitacionRepository, MailsDelPrestamista mails, Clock clock,
                        @Value("${app.invitaciones.dias-validez:7}") int diasValidez) {
        this.invitacionRepository = invitacionRepository;
        this.mails = mails;
        this.clock = clock;
        this.diasValidez = diasValidez;
    }

    /**
     * Crea una invitación para el cliente y deja sin efecto las anteriores que no usó.
     *
     * @param cliente cliente invitado
     * @return enlace y vencimiento
     */
    public InvitacionResponse crear(Cliente cliente) {
        LocalDateTime ahora = ahora();
        invitacionRepository.anularPendientes(cliente.getId(), ahora);
        String token = nuevoToken();
        Invitacion invitacion = invitacionRepository.save(Invitacion.builder()
                .prestamistaId(cliente.getPrestamistaId())
                .clienteId(cliente.getId())
                .tokenHash(hash(token))
                .expiraEn(ahora.plusDays(diasValidez))
                .build());
        return new InvitacionResponse(mails.enlace(cliente.getPrestamistaId(), "/invitacion/" + token),
                invitacion.getExpiraEn());
    }

    /**
     * @return ahora, en UTC
     */
    public LocalDateTime ahora() {
        return LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
    }

    /**
     * @param token token del enlace
     * @return SHA-256 en hexadecimal (lo que se guarda)
     */
    public static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    private static String nuevoToken() {
        byte[] bytes = new byte[BYTES_TOKEN];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
