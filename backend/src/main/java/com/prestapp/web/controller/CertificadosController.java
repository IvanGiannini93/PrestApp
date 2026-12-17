package com.prestapp.web.controller;

import com.prestapp.application.usecase.CertificadosUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint {@code ask} del <i>on-demand TLS</i> de Caddy (ver DEPLOY.md): 200 si el dominio puede tener certificado,
 * 404 si no. Es público: solo dice si un subdominio existe, lo mismo que {@code GET /api/v1/prestamistas/{slug}}.
 */
@RestController
@RequestMapping("/api/v1/tls")
@RequiredArgsConstructor
public class CertificadosController {

    private final CertificadosUseCase certificadosUseCase;

    /**
     * @param domain dominio para el que Caddy quiere un certificado
     * @return 200 sin cuerpo si se permite; 404 si no
     */
    @GetMapping("/permitido")
    public ResponseEntity<Void> permitido(@RequestParam(required = false) String domain) {
        return certificadosUseCase.permitido(domain)
                ? ResponseEntity.ok().build()
                : ResponseEntity.notFound().build();
    }
}
