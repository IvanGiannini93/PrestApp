package com.prestapp.application.dto.response;

import com.prestapp.domain.repository.MetricasPlataformaRepository.MetricasPrestamista;

import java.time.LocalDateTime;

/**
 * Un prestamista en el panel de la plataforma: sus datos y métricas, sin datos de sus clientes.
 *
 * @param id               id
 * @param nombre           nombre
 * @param slug             subdominio
 * @param url              dirección de su portal
 * @param estado           ACTIVO o SUSPENDIDO
 * @param creadoEn         fecha de alta
 * @param clientes         cantidad de clientes
 * @param prestamosActivos préstamos activos o en mora
 * @param ultimoAcceso     último ingreso de cualquiera de sus usuarios ({@code null} si nadie entró)
 * @param emailAdmin       usuario (mail) de su admin, el más antiguo ({@code null} si no tiene)
 */
public record PrestamistaPlataformaResponse(long id, String nombre, String slug, String url, String estado,
                                            LocalDateTime creadoEn, long clientes, long prestamosActivos,
                                            LocalDateTime ultimoAcceso, String emailAdmin) {

    /**
     * @param metricas métricas del prestamista
     * @param url      dirección de su portal
     * @return respuesta
     */
    public static PrestamistaPlataformaResponse de(MetricasPrestamista metricas, String url) {
        return new PrestamistaPlataformaResponse(metricas.id(), metricas.nombre(), metricas.slug(), url,
                metricas.estado().name(), metricas.creadoEn(), metricas.clientes(), metricas.prestamosActivos(),
                metricas.ultimoAcceso(), metricas.emailAdmin());
    }
}
