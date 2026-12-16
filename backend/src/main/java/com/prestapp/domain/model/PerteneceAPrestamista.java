package com.prestapp.domain.model;

/**
 * Entidad de negocio con dueño: un prestamista ({@code prestamista_id}).
 */
public interface PerteneceAPrestamista {

    /**
     * @return prestamista dueño del registro
     */
    Long getPrestamistaId();
}
