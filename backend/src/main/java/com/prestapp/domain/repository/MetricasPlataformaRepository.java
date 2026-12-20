package com.prestapp.domain.repository;

import com.prestapp.domain.model.enums.EstadoPrestamista;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Métricas de cada prestamista para el panel de la plataforma (SUPERADMIN). Solo cantidades y fechas: nunca datos
 * de los clientes. Necesita el contexto de plataforma.
 */
public interface MetricasPlataformaRepository {

    /**
     * Un prestamista con sus métricas.
     *
     * @param id               id
     * @param nombre           nombre
     * @param slug             subdominio
     * @param estado           ACTIVO o SUSPENDIDO
     * @param creadoEn         fecha de alta
     * @param clientes         cantidad de clientes
     * @param prestamosActivos préstamos ACTIVO o EN_MORA
     * @param ultimoAcceso     último ingreso de cualquiera de sus usuarios; {@code null} si nadie entró
     */
    record MetricasPrestamista(long id, String nombre, String slug, EstadoPrestamista estado, LocalDateTime creadoEn,
                               long clientes, long prestamosActivos, LocalDateTime ultimoAcceso,
                               String emailAdmin) {
    }

    /**
     * @return todos los prestamistas, por nombre
     */
    List<MetricasPrestamista> listar();

    /**
     * @param prestamistaId prestamista
     * @return sus métricas
     */
    MetricasPrestamista de(long prestamistaId);
}
