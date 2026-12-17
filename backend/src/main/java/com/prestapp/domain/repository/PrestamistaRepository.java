package com.prestapp.domain.repository;

import com.prestapp.domain.model.Prestamista;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio de prestamistas (tenants).
 */
public interface PrestamistaRepository {

    /**
     * @param slug identificador corto del prestamista
     * @return el prestamista, si existe
     */
    Optional<Prestamista> findBySlug(String slug);

    /**
     * @param id identificador del prestamista
     * @return el prestamista, si existe
     */
    Optional<Prestamista> findById(Long id);

    /**
     * @param prestamista prestamista a guardar
     * @return el prestamista guardado
     */
    Prestamista save(Prestamista prestamista);

    /**
     * Guarda y escribe el cambio en la base enseguida (para que lo vea una consulta SQL de la misma transacción).
     *
     * @param prestamista prestamista a guardar
     * @return el prestamista guardado
     */
    Prestamista saveAndFlush(Prestamista prestamista);

    /**
     * @return todos los prestamistas
     */
    List<Prestamista> findAll();
}
