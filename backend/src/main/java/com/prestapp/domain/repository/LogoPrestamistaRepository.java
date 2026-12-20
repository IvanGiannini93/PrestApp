package com.prestapp.domain.repository;

import com.prestapp.domain.model.LogoPrestamista;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Repositorio del logo de cada prestamista.
 */
public interface LogoPrestamistaRepository {

    /**
     * @param prestamistaId prestamista
     * @return su logo, si tiene
     */
    Optional<LogoPrestamista> findByPrestamistaId(Long prestamistaId);

    /**
     * Cuándo cambió el logo, sin leer la imagen: sirve de versión en su URL para que el navegador lo cachee.
     *
     * @param prestamistaId prestamista
     * @return fecha del último cambio, si tiene logo
     */
    Optional<LocalDateTime> actualizadoDe(Long prestamistaId);

    /**
     * @param logo logo a guardar (alta o reemplazo)
     * @return el logo guardado
     */
    LogoPrestamista save(LogoPrestamista logo);

    /**
     * @param prestamistaId prestamista cuyo logo se borra (si no tiene, no hace nada)
     */
    void deleteByPrestamistaId(Long prestamistaId);
}
